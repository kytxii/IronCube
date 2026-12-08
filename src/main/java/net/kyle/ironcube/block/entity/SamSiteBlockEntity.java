package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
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
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import java.util.Comparator;

/** Holds the SAM site's firework rocket ammo and picks the phantom it aims at. */
public class SamSiteBlockEntity extends LockableContainerBlockEntity {
	public static final int SIZE = 5;
	public static final double RANGE = 48;
	/** Firing height above the block origin; the model's pitch pivot sits here too (#4). */
	public static final double HEAD_HEIGHT = 1.0;
	private static final int SCAN_INTERVAL = 10;
	private static final int NO_TARGET = -1;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
	// Entity id, not saved with the world: the first scan after loading finds the target again.
	private int targetId = NO_TARGET;

	public SamSiteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAM_SITE, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, SamSiteBlockEntity samSite) {
		// Stagger turrets so they do not all scan on the same tick.
		if ((world.getTime() + pos.hashCode()) % SCAN_INTERVAL != 0) return;
		samSite.setTarget(samSite.findTarget(world));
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
		return world.raycast(new RaycastContext(head, aim, RaycastContext.ShapeType.COLLIDER,
			RaycastContext.FluidHandling.NONE, ShapeContext.absent())).getType() == HitResult.Type.MISS;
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
	public int size() {
		return SIZE;
	}

	/** Also checked by hoppers, so only firework rockets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return SamSiteScreenHandler.isAmmo(stack);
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
