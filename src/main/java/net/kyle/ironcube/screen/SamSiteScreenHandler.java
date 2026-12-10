package net.kyle.ironcube.screen;

import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class SamSiteScreenHandler extends AmmoScreenHandler {
	public static boolean isFirework(ItemStack stack) {
		return stack.isOf(Items.FIREWORK_ROCKET);
	}

	/** Client side: the slots mirror the server's inventory. */
	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory) {
		this(syncId, playerInventory, new SimpleInventory(SIZE));
	}

	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
		super(ModScreenHandlers.SAM_SITE, syncId, playerInventory, inventory);
	}

	@Override
	protected boolean isAmmo(ItemStack stack) {
		return isFirework(stack);
	}
}
