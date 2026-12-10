package net.kyle.ironcube.block;

import com.mojang.serialization.MapCodec;
import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import net.kyle.ironcube.block.entity.TurretBlockEntity;
import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class SamSiteBlock extends TurretBlock {
	public static final MapCodec<SamSiteBlock> CODEC = createCodec(SamSiteBlock::new);

	public SamSiteBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected Block getTopBlock() {
		return ModBlocks.SAM_SITE_TOP;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new SamSiteBlockEntity(pos, state);
	}

	/** Targeting and firing run on the server; the client only turns the head toward the synced target. */
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient
			? validateTicker(type, ModBlockEntities.SAM_SITE, TurretBlockEntity::clientTick)
			: validateTicker(type, ModBlockEntities.SAM_SITE, SamSiteBlockEntity::serverTick);
	}

	@Override
	protected BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.INVISIBLE; // drawn by the GeckoLib block entity renderer
	}
}
