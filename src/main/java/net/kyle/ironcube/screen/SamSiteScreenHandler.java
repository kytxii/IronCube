package net.kyle.ironcube.screen;

import net.kyle.ironcube.registry.ModItems;
import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;

public class SamSiteScreenHandler extends AmmoScreenHandler {
	public static boolean isMissile(ItemStack stack) {
		return stack.isOf(ModItems.INTERCEPTOR_MISSILE);
	}

	/** Client side: the slots mirror the server's inventory. */
	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory) {
		this(syncId, playerInventory, new SimpleInventory(SIZE), new ArrayPropertyDelegate(TurretSettings.SIZE));
	}

	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate settings) {
		super(ModScreenHandlers.SAM_SITE, syncId, playerInventory, inventory, settings);
	}

	@Override
	protected boolean isAmmo(ItemStack stack) {
		return isMissile(stack);
	}
}
