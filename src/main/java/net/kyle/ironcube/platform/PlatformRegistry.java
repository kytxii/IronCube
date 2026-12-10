package net.kyle.ironcube.platform;

import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
//? if forge {
/*import net.kyle.ironcube.platform.forge.IronCubeForge;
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
}
