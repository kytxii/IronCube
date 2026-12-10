package net.kyle.ironcube.screen;

import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class CramGunScreenHandler extends AmmoScreenHandler {
	public static boolean isIronNugget(ItemStack stack) {
		return stack.isOf(Items.IRON_NUGGET);
	}

	/** Client side: the slots mirror the server's inventory. */
	public CramGunScreenHandler(int syncId, PlayerInventory playerInventory) {
		this(syncId, playerInventory, new SimpleInventory(SIZE));
	}

	public CramGunScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
		super(ModScreenHandlers.CRAM_GUN, syncId, playerInventory, inventory);
	}

	@Override
	protected boolean isAmmo(ItemStack stack) {
		return isIronNugget(stack);
	}
}
