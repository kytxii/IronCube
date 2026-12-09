package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Holds the C-RAM gun's iron nugget ammo and picks the phantom it aims at. */
public class CramGunBlockEntity extends TurretBlockEntity {
	/** Firing height above the block origin; to be set from the model's gun pivot in #13. */
	public static final double HEAD_HEIGHT = 25 / 16.0;

	public CramGunBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRAM_GUN, pos, state);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, CramGunBlockEntity cramGun) {
		cramGun.scan(world);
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
