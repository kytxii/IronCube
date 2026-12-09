package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.entity.SamRocketEntity;
import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModSounds;
import net.kyle.ironcube.screen.SamSiteScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.Comparator;

/** Holds the SAM site's firework rocket ammo and picks the phantom it aims at. */
public class SamSiteBlockEntity extends LockableContainerBlockEntity implements GeoBlockEntity {
	public static final int SIZE = 5;
	public static final double RANGE = 48;
	/** Firing height above the block origin: the model's launcher pitch pivot (25 px). */
	public static final double HEAD_HEIGHT = 25 / 16.0;
	/** Controller and trigger names for the launch recoil, fired with triggerAnim (#5). */
	public static final String FIRE_CONTROLLER = "fire";
	public static final String LAUNCH_ANIM = "launch";
	private static final RawAnimation IDLE_SCAN = RawAnimation.begin().thenLoop("animation.idle_scan");
	private static final RawAnimation LAUNCH = RawAnimation.begin().thenPlay("animation.launch");
	private static final int SCAN_INTERVAL = 10;
	private static final int NO_TARGET = -1;
	/** Ticks between launches: 2 seconds, a multiple of SCAN_INTERVAL. */
	private static final int FIRE_INTERVAL = 40;
	/** Kills are credited to the nearest player within this many blocks. */
	private static final double CREDIT_RANGE = 64;
	/** Volume above 1 widens how far the launch can be heard: 16 blocks per 1.0, so 4 reaches about 64. */
	private static final float LAUNCH_SOUND_VOLUME = 4;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
	// Entity id, not saved with the world: the first scan after loading finds the target again.
	private int targetId = NO_TARGET;
	private long nextFireTime;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	/** Client-side smoothed aim, in model-space radians. */
	public final Aim aim = new Aim();

	public SamSiteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAM_SITE, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, SamSiteBlockEntity samSite) {
		// Stagger turrets so they do not all scan on the same tick.
		if ((world.getTime() + pos.hashCode()) % SCAN_INTERVAL != 0) return;
		samSite.setTarget(samSite.findTarget(world));
		samSite.tryFire(world);
	}

	/** Launches one rocket at the locked target, spending one firework from the ammo. */
	private void tryFire(World world) {
		Entity target = getTarget();
		if (target == null || world.getTime() < nextFireTime) return;
		for (ItemStack stack : ammo) {
			if (stack.isEmpty()) continue;
			stack.decrement(1);
			Vec3d head = getHeadPos();
			Vec3d direction = target.getBoundingBox().getCenter().subtract(head).normalize();
			// Start one block out along the aim so the rocket clears this turret's own blocks.
			SamRocketEntity rocket = SamRocketEntity.create(world, head.add(direction), direction, target);
			// A player as owner makes the kill count as theirs, which phantom membrane drops require.
			rocket.setOwner(world.getClosestPlayer(head.x, head.y, head.z, CREDIT_RANGE, false));
			world.spawnEntity(rocket);
			// Played twice at once: one sound is capped at full volume and this sample is quiet, so stacking makes it louder.
			for (int i = 0; i < 2; i++) {
				world.playSound(null, head.x, head.y, head.z, ModSounds.SAM_SITE_LAUNCH, SoundCategory.BLOCKS, LAUNCH_SOUND_VOLUME, 1);
			}
			triggerAnim(FIRE_CONTROLLER, LAUNCH_ANIM);
			if (world instanceof ServerWorld serverWorld) {
				Vec3d muzzle = head.add(direction.multiply(0.9));
				serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 10, 0.15, 0.15, 0.15, 0.03);
				serverWorld.spawnParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 4, 0.1, 0.1, 0.1, 0.02);
			}
			nextFireTime = world.getTime() + FIRE_INTERVAL;
			markDirty();
			return;
		}
	}

	private Entity findTarget(World world) {
		if (isEmpty()) return null;
		Entity current = getTarget();
		if (current != null && canTarget(world, current)) return current;
		Vec3d head = getHeadPos();
		return world.getEntitiesByClass(PhantomEntity.class, new Box(head, head).expand(RANGE), phantom -> canTarget(world, phantom))
			.stream()
			.min(Comparator.comparingDouble(phantom -> phantom.squaredDistanceTo(head)))
			.orElse(null);
	}

	/** In range, at or above the horizon, and in line of sight from the head. */
	private boolean canTarget(World world, Entity target) {
		if (!target.isAlive() || target.isRemoved()) return false;
		Vec3d head = getHeadPos();
		Vec3d aim = target.getBoundingBox().getCenter();
		if (aim.y < head.y || aim.squaredDistanceTo(head) > RANGE * RANGE) return false;
		// The head sits inside the turret's own top block, so skip both of its blocks.
		BlockHitResult hit = BlockView.raycast(head, aim, null, (ignored, blockPos) -> {
			if (blockPos.equals(pos) || blockPos.equals(pos.up())) return null;
			BlockState state = world.getBlockState(blockPos);
			return world.raycastBlock(head, aim, blockPos, state.getCollisionShape(world, blockPos, ShapeContext.absent()), state);
		}, ignored -> null);
		return hit == null;
	}

	private void setTarget(Entity target) {
		int id = target == null ? NO_TARGET : target.getId();
		if (id == targetId) return;
		targetId = id;
		if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	/** The locked phantom, or null. Works on both sides; the id is synced to clients. */
	public Entity getTarget() {
		return world == null || targetId == NO_TARGET ? null : world.getEntityById(targetId);
	}

	public Vec3d getHeadPos() {
		return Vec3d.ofBottomCenter(pos).add(0, HEAD_HEIGHT, 0);
	}

	/** Yaw toward the target in Minecraft's convention (0 = south, 90 = west), or 0 with no target. */
	public float getAimYaw() {
		Entity target = getTarget();
		if (target == null) return 0;
		Vec3d d = target.getBoundingBox().getCenter().subtract(getHeadPos());
		return (float) (MathHelper.atan2(d.z, d.x) * MathHelper.DEGREES_PER_RADIAN) - 90;
	}

	/** Elevation toward the target in degrees, 0 (horizon) to 90 (straight up), or 0 with no target. */
	public float getAimPitch() {
		Entity target = getTarget();
		if (target == null) return 0;
		Vec3d d = target.getBoundingBox().getCenter().subtract(getHeadPos());
		float pitch = (float) (MathHelper.atan2(d.y, d.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
		return MathHelper.clamp(pitch, 0, 90);
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}

	/** Only the target goes to the client; the ammo syncs through the screen handler. */
	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
		NbtCompound nbt = new NbtCompound();
		nbt.putInt("Target", targetId);
		return nbt;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "scan", 10,
			state -> getTarget() == null ? state.setAndContinue(IDLE_SCAN) : PlayState.STOP));
		controllers.add(new AnimationController<>(this, FIRE_CONTROLLER, 0, state -> PlayState.STOP)
			.triggerableAnim(LAUNCH_ANIM, LAUNCH));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	//? if forge {
	/*// The model is 2 blocks tall; don't cull it when only the top half is on screen.
	@Override
	public Box getRenderBoundingBox() {
		return new Box(pos).stretch(0, 1, 0);
	}
	*///?}

	/** Eases the rendered aim toward the target so the head turns instead of snapping. */
	public static class Aim {
		public float yaw, pitch;
		private boolean active;
		private long lastNanos;

		/** Starts from the bones' current (idle) pose the first frame a target appears. */
		public void follow(float fromYaw, float fromPitch, float toYaw, float toPitch, float rate) {
			long now = System.nanoTime();
			if (!active) {
				yaw = fromYaw;
				pitch = fromPitch;
				active = true;
				lastNanos = now;
			}
			float dt = Math.min((now - lastNanos) / 1e9f, 0.1f);
			lastNanos = now;
			float t = 1 - (float) Math.exp(-rate * dt);
			yaw += MathHelper.wrapDegrees((toYaw - yaw) * MathHelper.DEGREES_PER_RADIAN) * MathHelper.RADIANS_PER_DEGREE * t;
			pitch += (toPitch - pitch) * t;
		}

		public void reset() {
			active = false;
		}
	}

	@Override
	public int size() {
		return SIZE;
	}

	/** Also checked by hoppers, so only firework rockets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return SamSiteScreenHandler.isFirework(stack);
	}

	@Override
	protected DefaultedList<ItemStack> getHeldStacks() {
		return ammo;
	}

	@Override
	protected void setHeldStacks(DefaultedList<ItemStack> stacks) {
		ammo = stacks;
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.sam_site");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new SamSiteScreenHandler(syncId, playerInventory, this);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.readNbt(nbt, registries);
		ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
		Inventories.readNbt(nbt, ammo, registries);
		if (nbt.contains("Target")) targetId = nbt.getInt("Target");
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.writeNbt(nbt, registries);
		Inventories.writeNbt(nbt, ammo, registries);
	}
}
