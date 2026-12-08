package net.kyle.ironcube.block.entity;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.screen.SamSiteScreenHandler;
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

/** Holds the SAM site's firework rocket ammo. */
public class SamSiteBlockEntity extends LockableContainerBlockEntity {
	public static final int SIZE = 5;

	private DefaultedList<ItemStack> ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);

	public SamSiteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAM_SITE, pos, state);
	}

	@Override
	public int size() {
		return SIZE;
	}

	/** Also checked by hoppers, so only firework rockets get in from either side. */
	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return SamSiteScreenHandler.isAmmo(stack);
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
		return Text.translatable("container.ironcube.sam_site");
	}

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return new SamSiteScreenHandler(syncId, playerInventory, this);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.readNbt(nbt, registries);
		ammo = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
		Inventories.readNbt(nbt, ammo, registries);
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		super.writeNbt(nbt, registries);
		Inventories.writeNbt(nbt, ammo, registries);
	}
}
