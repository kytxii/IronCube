package net.kyle.ironcube.block;

import net.kyle.ironcube.platform.PlatformMenus;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

/** A turret that is 2 blocks tall: this base block plus an invisible top block, with an ammo inventory screen. */
public abstract class TurretBlock extends BlockWithEntity {
	protected TurretBlock(Settings settings) {
		super(settings);
	}

	/** The invisible block placed above this one. */
	protected abstract Block getTopBlock();

	/** The turret is 2 blocks tall: refuse placement unless the space above is free. */
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos above = ctx.getBlockPos().up();
		if (above.getY() >= ctx.getWorld().getTopY() || !ctx.getWorld().getBlockState(above).canReplace(ctx)) return null;
		return super.getPlacementState(ctx);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		world.setBlockState(pos.up(), getTopBlock().getDefaultState(), Block.NOTIFY_ALL);
	}

	/** Like a door: losing the top half removes the base (its ammo still drops). */
	@Override
	protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
			WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.UP && !neighborState.isOf(getTopBlock())) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (!world.isClient && world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory menu) {
			PlatformMenus.open(player, menu, pos);
		}
		return ActionResult.success(world.isClient);
	}

	@Override
	protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		ItemScatterer.onStateReplaced(state, newState, world, pos);
		super.onStateReplaced(state, world, pos, newState, moved);
	}
}
