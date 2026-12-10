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

/** Shared by the 2-block turrets: an ammo inventory, and picking and syncing the phantom they aim at. */
public abstract class TurretBlockEntity extends LockableContainerBlockEntity {
	public static final int SIZE = 5;
	public static final double RANGE = 48;
	private static final int SCAN_INTERVAL = 10;
	private static final int NO_TARGET = -1;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
	// Entity id, not saved with the world: the first scan after loading finds the target again.
	private int targetId = NO_TARGET;
	/** Client-side smoothed aim, in model-space radians. */
	public final Aim aim = new Aim();

	protected TurretBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Firing height above the block origin: the model's gun pitch pivot. */
	protected abstract double getHeadHeight();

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
