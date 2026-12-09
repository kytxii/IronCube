package net.kyle.ironcube.screen;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

/** One row of ammo slots over the player inventory, laid out like the hopper. */
public abstract class AmmoScreenHandler extends ScreenHandler {
	public static final int SIZE = 5;
	private final Inventory inventory;

	protected AmmoScreenHandler(ScreenHandlerType<?> type, int syncId, PlayerInventory playerInventory, Inventory inventory) {
		super(type, syncId);
		checkSize(inventory, SIZE);
		this.inventory = inventory;
		inventory.onOpen(playerInventory.player);

		for (int i = 0; i < SIZE; i++) {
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

	protected abstract boolean isAmmo(ItemStack stack);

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
