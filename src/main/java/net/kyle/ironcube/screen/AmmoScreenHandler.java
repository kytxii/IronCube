package net.kyle.ironcube.screen;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

/** Two rows of six ammo slots over the player inventory. */
public abstract class AmmoScreenHandler extends ScreenHandler {
	public static final int SIZE = 12;
	private static final int COLUMNS = 6;
	private final Inventory inventory;
	private final PropertyDelegate settings;

	protected AmmoScreenHandler(ScreenHandlerType<?> type, int syncId, PlayerInventory playerInventory, Inventory inventory,
			PropertyDelegate settings) {
		super(type, syncId);
		checkSize(inventory, SIZE);
		this.inventory = inventory;
		this.settings = settings;
		addProperties(settings);
		inventory.onOpen(playerInventory.player);

		for (int i = 0; i < SIZE; i++) {
			addSlot(new Slot(inventory, i, 35 + i % COLUMNS * 18, 20 + i / COLUMNS * 18) {
				@Override
				public boolean canInsert(ItemStack stack) {
					return isAmmo(stack);
				}
			});
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, row * 18 + 69));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(playerInventory, col, 8 + col * 18, 127));
		}
	}

	protected abstract boolean isAmmo(ItemStack stack);

	/** The setting at a TurretSettings index, kept in step with the server. */
	public boolean getSetting(int index) {
		return settings.get(index) != 0;
	}

	/** A target kind the server config has switched off. */
	public boolean isForbidden(int index) {
		return index < TurretSettings.TEAM_ONLY && !getSetting(TurretSettings.ALLOWED + index);
	}

	/** Team only access, for a viewer who does not own the turret. */
	public boolean isOwnerOnly(int index) {
		return index == TurretSettings.TEAM_ONLY && !getSetting(TurretSettings.VIEWER_IS_OWNER);
	}

	/** A screen button flips the setting with its index, unless the viewer may not. Runs on the server. */
	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (id < 0 || id > TurretSettings.TEAM_ONLY || !canUse(player)) return false;
		if (isForbidden(id) || isOwnerOnly(id)) return false;
		settings.set(id, getSetting(id) ? 0 : 1);
		return true;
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
