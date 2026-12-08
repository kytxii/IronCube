package net.kyle.ironcube.platform;

import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
//? if fabric {
/*import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
*///?}
//? if neoforge {
import net.kyle.ironcube.platform.neoforge.IronCubeNeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
//?}
//? if forge {
/*import net.kyle.ironcube.platform.forge.IronCubeForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
*///?}

/** Loader-specific registration helpers. */
public class PlatformRegistry {

	/** Registers value under id. Forge only accepts entries during that registry's RegisterEvent, so it queues them. */
	public static <V, T extends V> T register(Registry<V> registry, Identifier id, T value) {
		//? if forge {
		/*IronCubeForge.register(registry.getKey(), id, value);
		return value;
		*///?} else {
		return Registry.register(registry, id, value);
		//?}
	}

	/** Appends item to the vanilla Functional Blocks creative tab. */
	public static void addToFunctionalGroup(ItemConvertible item) {
		//? if fabric {
		/*ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(item));
		*///?} else if neoforge {
		IronCubeNeoForge.MOD_BUS.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey() == ItemGroups.FUNCTIONAL) event.add(item);
		});
		//?} else if forge {
		/*IronCubeForge.MOD_BUS.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey() == ItemGroups.FUNCTIONAL) event.accept(() -> item);
		});
		*///?}
	}
}
