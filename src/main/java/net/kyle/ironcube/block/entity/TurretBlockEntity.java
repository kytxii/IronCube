package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.TurretConfig;
import net.kyle.ironcube.block.TurretBlock;
import net.kyle.ironcube.screen.TurretSettings;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Team;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import java.util.Comparator;
import java.util.UUID;

/** Shared by the turrets: an ammo inventory, picking and syncing the target they aim at, and turning to face it. */
public abstract class TurretBlockEntity extends LockableContainerBlockEntity {
	public static final int SIZE = 12;
	public static final double RANGE = 48;
	private static final int SCAN_INTERVAL = 10;
	private static final int NO_TARGET = -1;
	/** How far below the horizon the head can aim: 20 degrees. */
	private static final float MIN_PITCH = -20 * MathHelper.RADIANS_PER_DEGREE;
	/** Kills of mobs are credited to the nearest player within this many blocks. */
	private static final double CREDIT_RANGE = 64;
	/** The furthest the head turns in one tick, on each axis: 9 degrees, so 180 a second. */
	private static final float TURN_STEP = 9 * MathHelper.RADIANS_PER_DEGREE;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
	// Entity id, not saved with the world: the first scan after loading finds the target again.
	private int targetId = NO_TARGET;
	// Where the head points, in model-space radians. Both sides turn it the same way, so it is not synced.
	private float yaw, pitch, lastYaw, lastPitch;
	private boolean aimed;
	// Which kinds of target this turret engages.
	private boolean targetPhantoms = true, targetHostiles, targetPlayers;
	// Set by the owner to stop anyone outside their team opening the turret.
	private boolean teamOnly;
	// Whoever placed the turret; the name is kept to find their team while they are offline.
	private UUID ownerId;
	private String ownerName;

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
			goalPitch = MathHelper.clamp((float) MathHelper.atan2(d.y, d.horizontalLength()), MIN_PITCH, MathHelper.HALF_PI);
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

	/** Whether any slot holds ammo this turret can fire; items it no longer accepts do not count. */
	protected boolean hasAmmo() {
		return getHeldStacks().stream().anyMatch(stack -> !stack.isEmpty() && isValid(0, stack));
	}

	private Entity findTarget(World world) {
		if (!hasAmmo()) return null;
		Entity current = getTarget();
		boolean keep = current != null && canTarget(world, current);
		if (keep && !isClaimed(current)) return current;
		Vec3d head = getHeadPos();
		Entity best = world.getEntitiesByClass(LivingEntity.class, new Box(head, head).expand(RANGE), entity -> canTarget(world, entity))
			.stream()
			.min(Comparator.comparing((LivingEntity entity) -> isClaimed(entity)).thenComparingDouble(entity -> entity.squaredDistanceTo(head)))
			.orElse(null);
		// A shared target is only dropped for a free one, so turrets do not swap back and forth.
		return keep && (best == null || isClaimed(best)) ? current : best;
	}

	/** Whether another turret has already taken this target, so a free one is preferred. */
	protected boolean isClaimed(Entity target) {
		return false;
	}

	/** A wanted kind, in range, no more than 20 degrees below the horizon, and in line of sight from the head. */
	protected boolean canTarget(World world, Entity target) {
		if (!target.isAlive() || target.isRemoved() || !isWanted(target)) return false;
		Vec3d head = getHeadPos();
		Vec3d aim = target.getBoundingBox().getCenter();
		Vec3d d = aim.subtract(head);
		if (MathHelper.atan2(d.y, d.horizontalLength()) < MIN_PITCH || d.lengthSquared() > RANGE * RANGE) return false;
		// The head sits inside the turret's own top block, so skip every block of the turret.
		int height = getCachedState().getBlock() instanceof TurretBlock turret ? turret.getTopBlockCount() : 1;
		BlockHitResult hit = BlockView.raycast(head, aim, null, (ignored, blockPos) -> {
			if (blockPos.getX() == pos.getX() && blockPos.getZ() == pos.getZ() && blockPos.getY() >= pos.getY() && blockPos.getY() <= pos.getY() + height) return null;
			BlockState state = world.getBlockState(blockPos);
			return world.raycastBlock(head, aim, blockPos, state.getCollisionShape(world, blockPos, ShapeContext.absent()), state);
		}, ignored -> null);
		return hit == null;
	}

	/** Whether the target is of a kind this turret is set to engage. */
	private boolean isWanted(Entity target) {
		if (target instanceof PhantomEntity) return targetPhantoms && TurretConfig.isAllowed(TurretSettings.PHANTOMS);
		if (target instanceof PlayerEntity player) {
			return targetPlayers && TurretConfig.isAllowed(TurretSettings.PLAYERS) && !isProtected(player);
		}
		return targetHostiles && TurretConfig.isAllowed(TurretSettings.HOSTILES) && target instanceof Monster && !isCalm(target);
	}

	/** A neutral monster, such as an enderman or zombified piglin, that is not angry at anyone. */
	private static boolean isCalm(Entity entity) {
		return entity instanceof Angerable neutral && neutral.getAngerTime() <= 0 && neutral.getAngryAt() == null
			&& !(entity instanceof MobEntity mob && mob.getTarget() != null);
	}

	/** Players the turret never hurts: its owner, their team, and anyone in creative or spectator. */
	public boolean isProtected(Entity entity) {
		if (!(entity instanceof PlayerEntity player)) return false;
		if (player.isCreative() || player.isSpectator() || player.getUuid().equals(ownerId)) return true;
		if (ownerName == null) return false;
		Team team = player.getWorld().getScoreboard().getScoreHolderTeam(ownerName);
		return team != null && team.equals(player.getScoreboardTeam());
	}

	public void setOwner(PlayerEntity owner) {
		ownerId = owner.getUuid();
		ownerName = owner.getNameForScoreboard();
		markDirty();
	}

	/**
	 * Who the damage is credited to; a player must be the attacker for phantom membranes to drop. Against players
	 * only the owner counts, as the nearest player could be the one being shot.
	 */
	protected PlayerEntity getCreditPlayer(World world, Entity target) {
		if (target instanceof PlayerEntity) return ownerId == null ? null : world.getPlayerByUuid(ownerId);
		Vec3d head = getHeadPos();
		return world.getClosestPlayer(head.x, head.y, head.z, CREDIT_RANGE, false);
	}

	/** Whether the player may open the turret and use its screen. */
	public boolean canAccess(PlayerEntity player) {
		return !teamOnly || isProtected(player);
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return super.canPlayerUse(player) && canAccess(player);
	}

	/** The screen's view of the settings, in TurretSettings order, with this viewer's ownership and what the server allows. */
	protected PropertyDelegate createSettings(PlayerEntity viewer) {
		boolean owner = viewer.getUuid().equals(ownerId);
		return new PropertyDelegate() {
			@Override
			public int get(int index) {
				if (index >= TurretSettings.ALLOWED) return TurretConfig.isAllowed(index - TurretSettings.ALLOWED) ? 1 : 0;
				boolean value = switch (index) {
					case TurretSettings.PHANTOMS -> targetPhantoms;
					case TurretSettings.HOSTILES -> targetHostiles;
					case TurretSettings.PLAYERS -> targetPlayers;
					case TurretSettings.TEAM_ONLY -> teamOnly;
					default -> owner;
				};
				return value ? 1 : 0;
			}

			@Override
			public void set(int index, int value) {
				boolean on = value != 0;
				switch (index) {
					case TurretSettings.PHANTOMS -> targetPhantoms = on;
					case TurretSettings.HOSTILES -> targetHostiles = on;
					case TurretSettings.PLAYERS -> targetPlayers = on;
					case TurretSettings.TEAM_ONLY -> teamOnly = on;
					default -> {
						return;
					}
				}
				markDirty();
				// Re-pick at once instead of waiting for the next scan.
				if (world != null && !world.isClient) setTarget(findTarget(world));
			}

			@Override
			public int size() {
				return TurretSettings.SIZE;
			}
		};
	}

	private void setTarget(Entity target) {
		int id = target == null ? NO_TARGET : target.getId();
		if (id == targetId) return;
		targetId = id;
		if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	/** The locked target, or null. Works on both sides; the id is synced to clients. */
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
		if (nbt.contains("TargetPhantoms")) targetPhantoms = nbt.getBoolean("TargetPhantoms");
		if (nbt.contains("TargetHostiles")) targetHostiles = nbt.getBoolean("TargetHostiles");
		if (nbt.contains("TargetPlayers")) targetPlayers = nbt.getBoolean("TargetPlayers");
		if (nbt.contains("TeamOnly")) teamOnly = nbt.getBoolean("TeamOnly");
		if (nbt.containsUuid("Owner")) ownerId = nbt.getUuid("Owner");
		if (nbt.contains("OwnerName")) ownerName = nbt.getString("OwnerName");
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.writeNbt(nbt, registries);
		Inventories.writeNbt(nbt, ammo, registries);
		nbt.putBoolean("TargetPhantoms", targetPhantoms);
		nbt.putBoolean("TargetHostiles", targetHostiles);
		nbt.putBoolean("TargetPlayers", targetPlayers);
		nbt.putBoolean("TeamOnly", teamOnly);
		if (ownerId != null) nbt.putUuid("Owner", ownerId);
		if (ownerName != null) nbt.putString("OwnerName", ownerName);
	}
}
