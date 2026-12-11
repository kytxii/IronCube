package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModParticles;
import net.kyle.ironcube.registry.ModSounds;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Holds the C-RAM gun's rounds, picks the target it aims at and shoots it. */
public class CramGunBlockEntity extends TurretBlockEntity implements GeoBlockEntity {
	/** Firing height above the block origin; to be set from the model's gun pivot in #13. */
	public static final double HEAD_HEIGHT = 25 / 16.0;
	/** Barrel spin runs while the gun is firing; the flag is synced so clients can animate it. */
	private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("animation.fire_spin");
	/** Ticks the barrels turn up before the first shot. */
	private static final int SPIN_UP = 20;
	/** Ticks without a target before the barrels stop; longer than the scan interval so a new target needs no spin-up. */
	private static final int SPIN_HOLD = 20;
	/** Blocks from the gun pivot to the muzzle: the model's barrel tip is 22 px out. */
	private static final double MUZZLE_DISTANCE = 22 / 16.0;
	/** One shot every tick: 20 per second. */
	private static final float SHOT_DAMAGE = 0.5f;
	private static final int SHOTS_PER_ITEM = 20;
	/** Volume above 1 widens how far a sound can be heard: 16 blocks per 1.0, so 4 reaches about 64. */
	private static final float SOUND_VOLUME = 4;
	/** Particles are sent to every player this close, so tracers show from far away. */
	private static final double PARTICLE_RANGE = 128;
	private static final int IMPACT_SOUND_INTERVAL = 4;
	/** Blocks a tracer streak travels each tick. */
	private static final double TRACER_SPEED = 8;
	private static final double TRACER_SPACING = 2;
	/** Ticks a tracer dot lasts. A new streak starts only this often, so dots never stack on one spot. */
	public static final int TRACER_TICKS = 4;

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private long lastEngagedTime = Long.MIN_VALUE / 2;
	private int spinTicks;
	private boolean firing;
	private int shotsLeft;
	private int shotCount;
	private final List<Tracer> tracers = new ArrayList<>();

	public CramGunBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRAM_GUN, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, CramGunBlockEntity cramGun) {
		cramGun.scan(world);
		cramGun.turn(world);
		cramGun.tryFire(world);
		cramGun.advanceTracers(world);
		boolean spinning = world.getTime() - cramGun.lastEngagedTime < SPIN_HOLD;
		if (!spinning) cramGun.spinTicks = 0;
		cramGun.setFiring(spinning);
	}

	/** Spins up, then fires one hitscan shot a tick at the locked target, spending an ammo item every SHOTS_PER_ITEM shots. */
	private void tryFire(World world) {
		Entity target = getTarget();
		if (target == null || !canTarget(world, target) || !hasAmmo()) return;
		lastEngagedTime = world.getTime();
		Vec3d head = getHeadPos();
		if (spinTicks < SPIN_UP) {
			// One clip as long as the spin-up, with the climb built into it.
			if (spinTicks == 0) {
				world.playSound(null, head.x, head.y, head.z, ModSounds.CRAM_GUN_SPIN_UP, SoundCategory.BLOCKS, SOUND_VOLUME, 1);
			}
			spinTicks++;
			return;
		}
		if (!isAimed()) return; // the barrels keep spinning while the head swings round
		loadShot();
		Vec3d aim = target.getBoundingBox().getCenter();
		Vec3d direction = aim.subtract(head).normalize();
		Vec3d muzzle = head.add(direction.multiply(MUZZLE_DISTANCE));
		PlayerEntity owner = getCreditPlayer(world, target);
		DamageSource source = owner == null ? world.getDamageSources().generic() : world.getDamageSources().playerAttack(owner);
		double length = aim.distanceTo(muzzle);
		Vec3d velocity = target.getVelocity();
		target.timeUntilRegen = 0; // otherwise the invulnerability frames after the first hit swallow the rest
		target.damage(source, SHOT_DAMAGE);
		target.setVelocity(velocity); // bullets do not push the target around
		target.velocityModified = false; // a player sent the restored velocity would be frozen in place
		if (shotCount % TRACER_TICKS == 0) tracers.add(new Tracer(muzzle, direction, length));
		world.playSound(null, muzzle.x, muzzle.y, muzzle.z, ModSounds.CRAM_GUN_SHOOT, SoundCategory.BLOCKS, SOUND_VOLUME, 1);
		if (++shotCount % IMPACT_SOUND_INTERVAL == 0) {
			world.playSound(null, aim.x, aim.y, aim.z, ModSounds.CRAM_GUN_IMPACT, SoundCategory.BLOCKS, SOUND_VOLUME, 1);
		}
		if (world instanceof ServerWorld serverWorld) {
			sendParticles(serverWorld, ModParticles.CRAM_TRACER, muzzle, 1);
			sendParticles(serverWorld, ParticleTypes.SMOKE, muzzle, 1);
			sendParticles(serverWorld, ParticleTypes.SMOKE, aim, 1);
		}
	}

	/** The shots left in an opened item count, so the last item is fired to the end. */
	@Override
	protected boolean hasAmmo() {
		return shotsLeft > 0 || super.hasAmmo();
	}

	/** Uses up one shot, taking an item from the first slot of rounds when the last one is spent; false with no ammo. */
	private boolean loadShot() {
		if (shotsLeft == 0) {
			for (ItemStack stack : getHeldStacks()) {
				if (!isValid(0, stack)) continue;
				stack.decrement(1);
				shotsLeft = SHOTS_PER_ITEM;
				markDirty();
				break;
			}
			if (shotsLeft == 0) return false;
		}
		shotsLeft--;
		markDirty(); // so the shots left in the opened item are saved
		return true;
	}

	/** Moves every tracer one step and draws the stretch it crossed, so a shot visibly travels to its target. */
	private void advanceTracers(World world) {
		if (tracers.isEmpty() || !(world instanceof ServerWorld serverWorld)) return;
		for (Iterator<Tracer> it = tracers.iterator(); it.hasNext();) {
			Tracer tracer = it.next();
			double end = Math.min(tracer.travelled + TRACER_SPEED, tracer.length);
			for (double d = tracer.travelled; d < end; d += TRACER_SPACING) {
				sendParticles(serverWorld, ModParticles.CRAM_TRACER, tracer.start.add(tracer.direction.multiply(d)), 1);
			}
			tracer.travelled = end;
			if (end >= tracer.length) it.remove();
		}
	}

	/** Sends the particle to every nearby player; the plain spawn only reaches 32 blocks. */
	private void sendParticles(ServerWorld world, ParticleEffect effect, Vec3d at, int count) {
		for (ServerPlayerEntity player : world.getPlayers()) {
			if (player.squaredDistanceTo(at) <= PARTICLE_RANGE * PARTICLE_RANGE) {
				world.spawnParticles(player, effect, true, at.x, at.y, at.z, count, 0.05, 0.05, 0.05, 0);
			}
		}
	}

	private void setFiring(boolean firing) {
		if (firing == this.firing) return;
		this.firing = firing;
		if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
		NbtCompound nbt = super.toInitialChunkDataNbt(registries);
		nbt.putBoolean("Firing", firing);
		return nbt;
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.readNbt(nbt, registries);
		if (nbt.contains("Firing")) firing = nbt.getBoolean("Firing");
		if (nbt.contains("ShotsLeft")) shotsLeft = nbt.getInt("ShotsLeft");
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.writeNbt(nbt, registries);
		nbt.putInt("ShotsLeft", shotsLeft);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "spin", 0,
			state -> firing ? state.setAndContinue(SPIN) : PlayState.STOP));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	//? if forge {
	/*// The model is 3 blocks tall; don't cull it when only the upper blocks are on screen.
	@Override
	public Box getRenderBoundingBox() {
		return new Box(pos).stretch(0, 2, 0);
	}
	*///?}

	private static class Tracer {
		final Vec3d start, direction;
		final double length;
		double travelled;

		Tracer(Vec3d start, Vec3d direction, double length) {
			this.start = start;
			this.direction = direction;
			this.length = length;
		}
	}

	@Override
	protected int getIdleScanTicks() {
		return 200;
	}

	@Override
	protected float getIdleScanDegrees() {
		return 50;
	}

	@Override
	protected double getHeadHeight() {
		return HEAD_HEIGHT;
	}

	/** Also checked by hoppers, so only C-RAM rounds get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return CramGunScreenHandler.isRounds(stack);
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.cram_gun");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new CramGunScreenHandler(syncId, playerInventory, this, createSettings(playerInventory.player));
	}
}
