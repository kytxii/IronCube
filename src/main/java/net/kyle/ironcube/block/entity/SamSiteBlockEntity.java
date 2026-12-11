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
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Holds the SAM site's Interceptor missiles and picks the target it aims at. */
public class SamSiteBlockEntity extends TurretBlockEntity implements GeoBlockEntity {
	/** Firing height above the block origin: the model's launcher pitch pivot (25 px). */
	public static final double HEAD_HEIGHT = 25 / 16.0;
	/** Controller and trigger names for the launch recoil, fired with triggerAnim (#5). */
	public static final String FIRE_CONTROLLER = "fire";
	public static final String LAUNCH_ANIM = "launch";
	private static final RawAnimation LAUNCH = RawAnimation.begin().thenPlay("animation.launch");
	/** Ticks between launches: 2 seconds. */
	private static final int FIRE_INTERVAL = 40;
	/** Volume above 1 widens how far the launch can be heard: 16 blocks per 1.0, so 4 reaches about 64. */
	private static final float LAUNCH_SOUND_VOLUME = 4;

	/** Every SAM site that has ticked on the server; weak, so unloaded ones drop out on their own. */
	private static final Set<SamSiteBlockEntity> SITES = Collections.newSetFromMap(new WeakHashMap<>());

	private long nextFireTime;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public SamSiteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAM_SITE, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, SamSiteBlockEntity samSite) {
		SITES.add(samSite);
		samSite.scan(world);
		samSite.turn(world);
		samSite.tryFire(world);
	}

	/** SAM sites split targets between them. */
	@Override
	protected boolean isClaimed(Entity target) {
		return SITES.stream().anyMatch(site -> site != this && !site.isRemoved() && site.getTarget() == target);
	}

	/** Launches one rocket at the locked target, spending one missile from the ammo. */
	private void tryFire(World world) {
		Entity target = getTarget();
		if (target == null || !isAimed() || world.getTime() < nextFireTime || !hasAmmo() || !canTarget(world, target)) return;
		for (ItemStack stack : getHeldStacks()) {
			if (!isValid(0, stack)) continue;
			stack.decrement(1);
			Vec3d head = getHeadPos();
			Vec3d direction = target.getBoundingBox().getCenter().subtract(head).normalize();
			// Start one block out along the aim so the rocket clears this turret's own blocks.
			SamRocketEntity rocket = SamRocketEntity.create(world, head.add(direction), direction, target);
			rocket.setOwner(getCreditPlayer(world, target));
			rocket.setSpared(this::isProtected);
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
	protected int getIdleScanTicks() {
		return 160;
	}

	@Override
	protected float getIdleScanDegrees() {
		return 60;
	}

	@Override
	protected double getHeadHeight() {
		return HEAD_HEIGHT;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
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

	/** Also checked by hoppers, so only Interceptor missiles get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return SamSiteScreenHandler.isMissile(stack);
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.sam_site");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new SamSiteScreenHandler(syncId, playerInventory, this, createSettings(playerInventory.player));
	}
}
