package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;

public class ModItems {
	public static final Item INTERCEPTOR_MISSILE = PlatformRegistry.register(Registries.ITEM, IronCube.id("interceptor_missile"),
		new Item(new Item.Settings()));

	/** C-RAM ammo; one item lasts several shots. */
	public static final Item CRAM_ROUNDS = PlatformRegistry.register(Registries.ITEM, IronCube.id("cram_rounds"),
		new Item(new Item.Settings()));

	/** Loading this class registers the items above; the call just forces that. */
	public static void register() {
	}
}
