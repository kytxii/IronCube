package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.screen.AmmoScreenHandler;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;

/** Holds the C-RAM gun's iron nugget ammo. */
public class CramGunBlockEntity extends LockableContainerBlockEntity {
	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(AmmoScreenHandler.SIZE, ItemStack.EMPTY);

	public CramGunBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRAM_GUN, pos, state);
	}

	@Override
	public int size() {
		return AmmoScreenHandler.SIZE;
	}

	/** Also checked by hoppers, so only iron nuggets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return CramGunScreenHandler.isIronNugget(stack);
	}

	@Override
	protected DefaultedList<ItemStack> getHeldStacks() {
		return ammo;
	}

	@Override
	protected void setHeldStacks(DefaultedList<ItemStack> stacks) {
		ammo = stacks;
	}

	@Override
	protected Text getContainerName() {
		return Text.translatable("container.ironcube.cram_gun");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new CramGunScreenHandler(syncId, playerInventory, this);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.readNbt(nbt, registries);
		ammo = DefaultedList.ofSize(AmmoScreenHandler.SIZE, ItemStack.EMPTY);
		Inventories.readNbt(nbt, ammo, registries);
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.writeNbt(nbt, registries);
		Inventories.writeNbt(nbt, ammo, registries);
	}
}
