package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.block.TurretBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import java.util.Comparator;

/** Shared by the turrets: an ammo inventory, picking and syncing the phantom they aim at, and turning to face it. */
public abstract class TurretBlockEntity extends LockableContainerBlockEntity {
	public static final int SIZE = 5;
	public static final double RANGE = 48;
	private static final int SCAN_INTERVAL = 10;
	private static final int NO_TARGET = -1;
	/** The furthest the head turns in one tick, on each axis: 9 degrees, so 180 a second. */
	private static final float TURN_STEP = 9 * MathHelper.RADIANS_PER_DEGREE;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
	// Entity id, not saved with the world: the first scan after loading finds the target again.
	private int targetId = NO_TARGET;
	// Where the head points, in model-space radians. Both sides turn it the same way, so it is not synced.
	private float yaw, pitch, lastYaw, lastPitch;
	private boolean aimed;

	protected TurretBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Firing height above the block origin: the model's gun pitch pivot. */
	protected abstract double getHeadHeight();

	/** Length of one idle sweep in ticks. */
	protected abstract int getIdleScanTicks();

	/** How far the idle sweep swings to each side, in degrees. */
	protected abstract float getIdleScanDegrees();

	public static void clientTick(World world, BlockPos pos, BlockState state, TurretBlockEntity turret) {
		turret.turn(world);
	}

	/** Turns the head one step toward the target, or along the idle sweep with no target. */
	protected void turn(World world) {
		Entity target = getTarget();
		float goalYaw, goalPitch;
		if (target == null) {
			float phase = world.getTime() % getIdleScanTicks() * MathHelper.TAU / getIdleScanTicks();
			goalYaw = -getIdleScanDegrees() * MathHelper.RADIANS_PER_DEGREE * MathHelper.sin(phase);
			goalPitch = (15 - 5 * MathHelper.cos(phase)) * MathHelper.RADIANS_PER_DEGREE;
		} else {
			// Model space: the gun front faces -Z at rest.
			Vec3d d = target.getBoundingBox().getCenter().subtract(getHeadPos());
			goalYaw = (float) MathHelper.atan2(-d.x, -d.z);
			goalPitch = MathHelper.clamp((float) MathHelper.atan2(d.y, d.horizontalLength()), 0, MathHelper.HALF_PI);
		}
		float yawLeft = wrap(goalYaw - yaw);
		float pitchLeft = goalPitch - pitch;
		aimed = target != null && Math.abs(yawLeft) <= TURN_STEP && Math.abs(pitchLeft) <= TURN_STEP;
		lastYaw = yaw;
		lastPitch = pitch;
		yaw = wrap(yaw + MathHelper.clamp(yawLeft, -TURN_STEP, TURN_STEP));
		pitch += MathHelper.clamp(pitchLeft, -TURN_STEP, TURN_STEP);
	}

	private static float wrap(float radians) {
		return MathHelper.wrapDegrees(radians * MathHelper.DEGREES_PER_RADIAN) * MathHelper.RADIANS_PER_DEGREE;
	}

	/** Whether the last turn brought the head onto the target, so it may fire. */
	protected boolean isAimed() {
		return aimed;
	}

	/** Head yaw between the last tick and this one, for rendering. */
	public float getHeadYaw(float tickDelta) {
		return lastYaw + wrap(yaw - lastYaw) * tickDelta;
	}

	public float getHeadPitch(float tickDelta) {
		return MathHelper.lerp(tickDelta, lastPitch, pitch);
	}

	/** Re-picks the target every SCAN_INTERVAL ticks; true on the ticks it did, so callers can act on the fresh target. */
	protected boolean scan(World world) {
		// Stagger turrets so they do not all scan on the same tick.
		if ((world.getTime() + pos.hashCode()) % SCAN_INTERVAL != 0) return false;
		setTarget(findTarget(world));
		return true;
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
	protected boolean canTarget(World world, Entity target) {
		if (!target.isAlive() || target.isRemoved()) return false;
		Vec3d head = getHeadPos();
		Vec3d aim = target.getBoundingBox().getCenter();
		if (aim.y < head.y || aim.squaredDistanceTo(head) > RANGE * RANGE) return false;
		// The head sits inside the turret's own top block, so skip every block of the turret.
		int height = getCachedState().getBlock() instanceof TurretBlock turret ? turret.getTopBlockCount() : 1;
		BlockHitResult hit = BlockView.raycast(head, aim, null, (ignored, blockPos) -> {
			if (blockPos.getX() == pos.getX() && blockPos.getZ() == pos.getZ() && blockPos.getY() >= pos.getY() && blockPos.getY() <= pos.getY() + height) return null;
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
		return Vec3d.ofBottomCenter(pos).add(0, getHeadHeight(), 0);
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
	public int size() {
		return SIZE;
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
