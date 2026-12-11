package net.kyle.ironcube.entity;

import net.kyle.ironcube.client.SamRocketSoundInstance;
import net.kyle.ironcube.registry.ModEntities;
import net.kyle.ironcube.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Predicate;

/** Flies out of a SAM site, curves toward its target and explodes without breaking blocks. */
public class SamRocketEntity extends ProjectileEntity implements GeoEntity {
	public static final double SPEED = 1.2;
	public static final float POWER = 3;
	/** Vanilla damage at power 3 tops out near 40; 0.4 leaves about 16, so a 20-health phantom takes 2 rockets. */
	private static final float DAMAGE_SCALE = 0.4f;
	/** The vanilla explosion only supplies sound and particles at this tiny power; damageNearby does the damage. */
	private static final float EFFECTS_POWER = 0.1f;
	private static final double TURN_RATE = Math.toRadians(10);
	private static final int MAX_LIFETIME = 100;
	private static final double RENDER_DISTANCE = 128;
	private static final int NO_TARGET = -1;

	// Server only. Rockets are never saved with the world, so this never has to survive a reload.
	private int targetId = NO_TARGET;
	/** Entities the blast leaves unhurt; server only, like the target. */
	private Predicate<Entity> spared = entity -> false;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public SamRocketEntity(EntityType<? extends SamRocketEntity> type, World world) {
		super(type, world);
		setNoGravity(true);
	}

	/** Creates a rocket at start heading along direction (unit vector) toward target. */
	public static SamRocketEntity create(World world, Vec3d start, Vec3d direction, Entity target) {
		SamRocketEntity rocket = new SamRocketEntity(ModEntities.SAM_ROCKET, world);
		rocket.setPosition(start);
		rocket.setVelocity(direction.multiply(SPEED));
		rocket.targetId = target.getId();
		rocket.faceVelocity();
		rocket.prevYaw = rocket.getYaw();
		rocket.prevPitch = rocket.getPitch();
		return rocket;
	}

	public void setSpared(Predicate<Entity> spared) {
		this.spared = spared;
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
	}

	private Entity getTarget() {
		return targetId == NO_TARGET ? null : getWorld().getEntityById(targetId);
	}

	/** Vanilla only draws an entity within about 64 times its hitbox size (16 blocks here); draw the rocket out to its tracking range. */
	@Override
	public boolean shouldRender(double distance) {
		return distance < RENDER_DISTANCE * RENDER_DISTANCE;
	}

	/** Only the locked target stops the rocket; blocks always do. */
	@Override
	protected boolean canHit(Entity entity) {
		return entity.getId() == targetId && entity.isAlive();
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			if (age == 1) SamRocketSoundInstance.start(this);
			spawnTrail();
		} else {
			steer();
			HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
			if (hit.getType() != HitResult.Type.MISS) {
				detonate(hit.getPos());
				return;
			}
			if (age >= MAX_LIFETIME) {
				detonate(getPos());
				return;
			}
		}
		setPosition(getPos().add(getVelocity()));
		faceVelocity();
	}

	/** Smoke and flame behind the rocket; alwaysSpawn skips the 32-block particle cutoff so the trail shows from far away. */
	private void spawnTrail() {
		Vec3d velocity = getVelocity();
		for (int i = 0; i < 2; i++) {
			Vec3d at = getPos().subtract(velocity.multiply(i * 0.5));
			getWorld().addParticle(ParticleTypes.LARGE_SMOKE, true, at.x, at.y + 0.125, at.z, 0, 0, 0);
		}
		getWorld().addParticle(ParticleTypes.FLAME, true, getX(), getY() + 0.125, getZ(), 0, 0, 0);
	}

	/** Turns the velocity toward the target by at most TURN_RATE this tick. */
	private void steer() {
		Entity target = getTarget();
		if (target == null || !target.isAlive()) {
			targetId = NO_TARGET;
			return;
		}
		Vec3d current = getVelocity().normalize();
		Vec3d wanted = target.getBoundingBox().getCenter().subtract(getPos()).normalize();
		double angle = Math.acos(MathHelper.clamp(current.dotProduct(wanted), -1, 1));
		Vec3d direction = wanted;
		if (angle > TURN_RATE) {
			double sin = Math.sin(angle);
			double fraction = TURN_RATE / angle;
			direction = current.multiply(Math.sin((1 - fraction) * angle) / sin).add(wanted.multiply(Math.sin(fraction * angle) / sin));
		}
		setVelocity(direction.multiply(SPEED));
	}

	private void faceVelocity() {
		Vec3d velocity = getVelocity();
		setYaw((float) (MathHelper.atan2(-velocity.x, velocity.z) * MathHelper.DEGREES_PER_RADIAN));
		setPitch((float) (-MathHelper.atan2(velocity.y, velocity.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN));
	}

	/** Damages every entity in the blast radius but leaves blocks alone. */
	private void detonate(Vec3d at) {
		World world = getWorld();
		// Below power 2 vanilla draws the small particle, so hand it the big one.
		Explosion explosion = world.createExplosion(this, null, null, at.x, at.y, at.z, EFFECTS_POWER, false, World.ExplosionSourceType.NONE,
			ParticleTypes.EXPLOSION_EMITTER, ParticleTypes.EXPLOSION_EMITTER, Registries.SOUND_EVENT.getEntry(ModSounds.SAM_ROCKET_EXPLODE));
		damageNearby(world, explosion, at);
		discard();
	}

	/** Vanilla explosion damage falloff, scaled down. */
	private void damageNearby(World world, Explosion explosion, Vec3d at) {
		double radius = POWER * 2;
		for (Entity entity : world.getOtherEntities(this, new Box(at, at).expand(radius), e -> !e.isImmuneToExplosion(explosion) && !spared.test(e))) {
			double distance = Math.sqrt(entity.squaredDistanceTo(at)) / radius;
			if (distance > 1) continue;
			double impact = (1 - distance) * Explosion.getExposure(at, entity);
			float damage = (float) ((impact * impact + impact) / 2 * 7 * radius + 1) * DAMAGE_SCALE;
			entity.timeUntilRegen = 0; // rockets landing together would otherwise count only once
			entity.damage(world.getDamageSources().explosion(explosion), damage);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}
}
