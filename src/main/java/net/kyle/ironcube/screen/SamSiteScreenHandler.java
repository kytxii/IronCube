package net.kyle.ironcube.screen;

import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** One row of ammo slots over the player inventory, laid out like the hopper. */
public class SamSiteScreenHandler extends ScreenHandler {
	private final Inventory inventory;

	public static boolean isAmmo(ItemStack stack) {
		return stack.isOf(Items.FIREWORK_ROCKET);
	}

	/** Client side: the slots mirror the server's inventory. */
	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory) {
		this(syncId, playerInventory, new SimpleInventory(SamSiteBlockEntity.SIZE));
	}

	public SamSiteScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
		super(ModScreenHandlers.SAM_SITE, syncId);
		checkSize(inventory, SamSiteBlockEntity.SIZE);
		this.inventory = inventory;
		inventory.onOpen(playerInventory.player);

		for (int i = 0; i < SamSiteBlockEntity.SIZE; i++) {
			addSlot(new Slot(inventory, i, 44 + i * 18, 20) {
				@Override
				public boolean canInsert(ItemStack stack) {
					return isAmmo(stack);
				}
			});
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, row * 18 + 51));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(playerInventory, col, 8 + col * 18, 109));
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return inventory.canPlayerUse(player);
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasStack()) return ItemStack.EMPTY;
		ItemStack stack = slot.getStack();
		ItemStack original = stack.copy();
		int size = inventory.size();
		if (slotIndex < size) {
			if (!insertItem(stack, size, slots.size(), true)) return ItemStack.EMPTY;
		} else if (!insertItem(stack, 0, size, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
		else slot.markDirty();
		return original;
	}

	@Override
	public void onClosed(PlayerEntity player) {
		super.onClosed(player);
		inventory.onClose(player);
	}
}
