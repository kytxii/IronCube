//? if neoforge {
package net.kyle.ironcube.platform.neoforge;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.IronCubeClient;
import net.minecraft.registry.RegistryKeys;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(IronCube.MOD_ID)
public class IronCubeNeoForge {
	// The mod event bus; platform shims add their NeoForge event listeners to it.
	public static IEventBus MOD_BUS;

	public IronCubeNeoForge(IEventBus modBus) {
		MOD_BUS = modBus;
		// NeoForge only accepts registrations while RegisterEvent fires (every vanilla registry is
		// open for the whole pass), so run common, then client, init on the first one: blocks.
		modBus.addListener((RegisterEvent event) -> {
			if (!event.getRegistryKey().equals(RegistryKeys.BLOCK)) return;
			IronCube.init();
			if (FMLEnvironment.dist.isClient()) IronCubeClient.init();
		});
	}
}
//?}
