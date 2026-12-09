package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.entity.SamRocketEntity;
import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModSounds;
import net.kyle.ironcube.screen.SamSiteScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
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

/** Holds the SAM site's firework rocket ammo and picks the phantom it aims at. */
public class SamSiteBlockEntity extends TurretBlockEntity implements GeoBlockEntity {
	/** Firing height above the block origin: the model's launcher pitch pivot (25 px). */
	public static final double HEAD_HEIGHT = 25 / 16.0;
	/** Controller and trigger names for the launch recoil, fired with triggerAnim (#5). */
	public static final String FIRE_CONTROLLER = "fire";
	public static final String LAUNCH_ANIM = "launch";
	private static final RawAnimation IDLE_SCAN = RawAnimation.begin().thenLoop("animation.idle_scan");
	private static final RawAnimation LAUNCH = RawAnimation.begin().thenPlay("animation.launch");
	/** Ticks between launches: 2 seconds, a multiple of SCAN_INTERVAL. */
	private static final int FIRE_INTERVAL = 40;
	/** Kills are credited to the nearest player within this many blocks. */
	private static final double CREDIT_RANGE = 64;
	/** Volume above 1 widens how far the launch can be heard: 16 blocks per 1.0, so 4 reaches about 64. */
	private static final float LAUNCH_SOUND_VOLUME = 4;

	private long nextFireTime;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public SamSiteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAM_SITE, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, SamSiteBlockEntity samSite) {
		if (samSite.scan(world)) samSite.tryFire(world);
	}

	/** Launches one rocket at the locked target, spending one firework from the ammo. */
	private void tryFire(World world) {
		Entity target = getTarget();
		if (target == null || world.getTime() < nextFireTime) return;
		for (ItemStack stack : getHeldStacks()) {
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

	@Override
	protected double getHeadHeight() {
		return HEAD_HEIGHT;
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

	/** Also checked by hoppers, so only firework rockets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return SamSiteScreenHandler.isFirework(stack);
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.sam_site");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new SamSiteScreenHandler(syncId, playerInventory, this);
	}
}
