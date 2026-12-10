//? if forge {
/*package net.kyle.ironcube.platform.forge;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.IronCubeClient;
import net.kyle.ironcube.platform.PlatformClient;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mod(IronCube.MOD_ID)
public class IronCubeForge {
	// The mod event bus; platform shims add their Forge event listeners to it.
	public static IEventBus MOD_BUS;
	// Forge locks every registry except the one whose RegisterEvent is firing, so
	// PlatformRegistry.register queues entries here for their own registry's event.
	private static final List<Consumer<RegisterEvent>> PENDING = new ArrayList<>();

	public IronCubeForge() {
		MOD_BUS = FMLJavaModLoadingContext.get().getModEventBus();
		if (FMLEnvironment.dist.isClient()) PlatformClient.registerConfigScreen();
		// Run common (then client) init on the first RegisterEvent, blocks, then let each
		// event register its queued entries.
		MOD_BUS.addListener((RegisterEvent event) -> {
			if (event.getRegistryKey().equals(RegistryKeys.BLOCK)) {
				IronCube.init();
				if (FMLEnvironment.dist.isClient()) IronCubeClient.init();
			}
			PENDING.forEach(entry -> entry.accept(event));
		});
	}

	public static <T> void register(RegistryKey<? extends Registry<T>> key, Identifier id, T value) {
		PENDING.add(event -> event.register(key, id, () -> value));
	}
}
*///?}
