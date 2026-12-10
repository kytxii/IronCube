package net.kyle.ironcube.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import java.util.function.Supplier;

/** Invisible upper half that reserves the space a 2-block turret model renders into. */
public class TurretTopBlock extends Block {
	private final Supplier<Block> base;

	/** base is a supplier because the base block is registered after this one. */
	public TurretTopBlock(Settings settings, Supplier<Block> base) {
		super(settings);
		this.base = base;
	}

	@Override
	protected BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.INVISIBLE;
	}

	/** The base block below, past any top blocks stacked under this one. */
	private BlockPos findBase(World world, BlockPos pos) {
		BlockPos below = pos.down();
		while (world.getBlockState(below).isOf(this)) below = below.down();
		return below;
	}

	/** Disappears when the base, or the top block under it, is gone. */
	@Override
	protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
			WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.DOWN && !neighborState.isOf(base.get()) && !neighborState.isOf(this)) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}

	/** Mining the top breaks the base, which drops the block and its ammo. */
	@Override
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (!world.isClient) world.breakBlock(findBase(world, pos), !player.isCreative(), player);
		return super.onBreak(world, pos, state, player);
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		BlockPos below = findBase(world, pos);
		return world.getBlockState(below).onUse(world, player, hit.withBlockPos(below));
	}

	@Override
	public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
		return new ItemStack(base.get());
	}
}
