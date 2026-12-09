package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModSounds;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Holds the C-RAM gun's iron nugget ammo, picks the phantom it aims at and shoots it. */
public class CramGunBlockEntity extends TurretBlockEntity {
	/** Firing height above the block origin; to be set from the model's gun pivot in #13. */
	public static final double HEAD_HEIGHT = 25 / 16.0;
	/** One shot every tick: 20 per second. */
	private static final float SHOT_DAMAGE = 0.25f;
	private static final int SHOTS_PER_NUGGET = 10;
	/** Kills are credited to the nearest player within this many blocks. */
	private static final double CREDIT_RANGE = 64;
	/** Volume above 1 widens how far a sound can be heard: 16 blocks per 1.0, so 4 reaches about 64. */
	private static final float SOUND_VOLUME = 4;
	/** Blocks a tracer streak travels each tick. */
	private static final double TRACER_SPEED = 8;
	private static final double TRACER_SPACING = 2;
	/** Particles are sent to every player this close, so tracers show from far away. */
	private static final double PARTICLE_RANGE = 128;
	private static final int IMPACT_SOUND_INTERVAL = 4;

	private int shotsLeft;
	private int shotCount;
	private final List<Tracer> tracers = new ArrayList<>();

	public CramGunBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRAM_GUN, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, CramGunBlockEntity cramGun) {
		cramGun.scan(world);
		cramGun.tryFire(world);
		cramGun.advanceTracers(world);
	}

	/** Fires one hitscan shot at the locked target, spending a nugget every SHOTS_PER_NUGGET shots. */
	private void tryFire(World world) {
		Entity target = getTarget();
		if (target == null || !canTarget(world, target) || !loadShot()) return;
		Vec3d head = getHeadPos();
		Vec3d aim = target.getBoundingBox().getCenter();
		Vec3d direction = aim.subtract(head).normalize();
		Vec3d muzzle = head.add(direction);
		double length = aim.distanceTo(muzzle);
		// A player as attacker makes the kill count as theirs, which phantom membrane drops require.
		PlayerEntity owner = world.getClosestPlayer(head.x, head.y, head.z, CREDIT_RANGE, false);
		DamageSource source = owner == null ? world.getDamageSources().generic() : world.getDamageSources().playerAttack(owner);
		Vec3d velocity = target.getVelocity();
		target.timeUntilRegen = 0; // otherwise the invulnerability frames after the first hit swallow the rest
		target.damage(source, SHOT_DAMAGE);
		target.setVelocity(velocity); // bullets do not push the target around
		tracers.add(new Tracer(muzzle, direction, length));
		world.playSound(null, muzzle.x, muzzle.y, muzzle.z, ModSounds.CRAM_GUN_SHOOT, SoundCategory.BLOCKS, SOUND_VOLUME, 1);
		if (++shotCount % IMPACT_SOUND_INTERVAL == 0) {
			world.playSound(null, aim.x, aim.y, aim.z, ModSounds.CRAM_GUN_IMPACT, SoundCategory.BLOCKS, SOUND_VOLUME, 1);
		}
		if (world instanceof ServerWorld serverWorld) {
			sendParticles(serverWorld, ParticleTypes.FLAME, muzzle, 2);
			sendParticles(serverWorld, ParticleTypes.SMOKE, muzzle, 1);
			sendParticles(serverWorld, ParticleTypes.SMOKE, aim, 1);
		}
	}

	/** Uses up one shot, taking a nugget from the first non-empty slot when the last one is spent; false with no ammo. */
	private boolean loadShot() {
		if (shotsLeft == 0) {
			for (ItemStack stack : getHeldStacks()) {
				if (stack.isEmpty()) continue;
				stack.decrement(1);
				shotsLeft = SHOTS_PER_NUGGET;
				markDirty();
				break;
			}
			if (shotsLeft == 0) return false;
		}
		shotsLeft--;
		return true;
	}

	/** Moves every tracer one step and draws the stretch it crossed, so a shot visibly travels to its target. */
	private void advanceTracers(World world) {
		if (tracers.isEmpty() || !(world instanceof ServerWorld serverWorld)) return;
		for (Iterator<Tracer> it = tracers.iterator(); it.hasNext();) {
			Tracer tracer = it.next();
			double end = Math.min(tracer.travelled + TRACER_SPEED, tracer.length);
			for (double d = tracer.travelled; d < end; d += TRACER_SPACING) {
				sendParticles(serverWorld, ParticleTypes.FLAME, tracer.start.add(tracer.direction.multiply(d)), 1);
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
	protected double getHeadHeight() {
		return HEAD_HEIGHT;
	}

	/** Also checked by hoppers, so only iron nuggets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return CramGunScreenHandler.isIronNugget(stack);
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.cram_gun");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new CramGunScreenHandler(syncId, playerInventory, this);
	}
}
