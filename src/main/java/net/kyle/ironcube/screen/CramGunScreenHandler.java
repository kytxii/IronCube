package net.kyle.ironcube.screen;

import net.kyle.ironcube.registry.ModItems;
import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;

public class CramGunScreenHandler extends AmmoScreenHandler {
	public static boolean isRounds(ItemStack stack) {
		return stack.isOf(ModItems.CRAM_ROUNDS);
	}

	/** Client side: the slots mirror the server's inventory. */
	public CramGunScreenHandler(int syncId, PlayerInventory playerInventory) {
		this(syncId, playerInventory, new SimpleInventory(SIZE), new ArrayPropertyDelegate(TurretSettings.SIZE));
	}

	public CramGunScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate settings) {
		super(ModScreenHandlers.CRAM_GUN, syncId, playerInventory, inventory, settings);
	}

	@Override
	protected boolean isAmmo(ItemStack stack) {
		return isRounds(stack);
	}
}
