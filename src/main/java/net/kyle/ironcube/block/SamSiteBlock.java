package net.kyle.ironcube.block;

import com.mojang.serialization.MapCodec;
import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import net.kyle.ironcube.platform.PlatformMenus;
import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public class SamSiteBlock extends BlockWithEntity {
	public static final MapCodec<SamSiteBlock> CODEC = createCodec(SamSiteBlock::new);

	public SamSiteBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new SamSiteBlockEntity(pos, state);
	}

	/** Targeting runs on the server only; the client reads the synced target. */
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.SAM_SITE, SamSiteBlockEntity::serverTick);
	}

	@Override
	protected BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.INVISIBLE; // drawn by the GeckoLib block entity renderer
	}

	/** The turret is 2 blocks tall: refuse placement unless the space above is free. */
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos above = ctx.getBlockPos().up();
		if (above.getY() >= ctx.getWorld().getTopY() || !ctx.getWorld().getBlockState(above).canReplace(ctx)) return null;
		return super.getPlacementState(ctx);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		world.setBlockState(pos.up(), ModBlocks.SAM_SITE_TOP.getDefaultState(), Block.NOTIFY_ALL);
	}

	/** Like a door: losing the top half removes the base (its ammo still drops). */
	@Override
	protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
			WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.UP && !neighborState.isOf(ModBlocks.SAM_SITE_TOP)) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (!world.isClient && world.getBlockEntity(pos) instanceof SamSiteBlockEntity samSite) {
			PlatformMenus.open(player, samSite, pos);
		}
		return ActionResult.success(world.isClient);
	}

	@Override
	protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		ItemScatterer.onStateReplaced(state, newState, world, pos);
		super.onStateReplaced(state, world, pos, newState, moved);
	}
}
