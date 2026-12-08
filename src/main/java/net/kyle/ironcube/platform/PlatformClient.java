package net.kyle.ironcube.platform;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
//? if neoforge {
import net.kyle.ironcube.platform.neoforge.IronCubeNeoForge;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}
//? if forge {
/*import net.kyle.ironcube.platform.forge.IronCubeForge;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
*///?}

/** Loader-specific client hooks. Only call from client code. */
public class PlatformClient {

	/** Links a screen handler type to the screen that draws it. */
	public static <M extends ScreenHandler, U extends Screen & ScreenHandlerProvider<M>> void registerScreen(
			ScreenHandlerType<M> type, HandledScreens.Provider<M, U> screen) {
		//? if fabric {
		/*HandledScreens.register(type, screen);
		*///?} else if neoforge {
		IronCubeNeoForge.MOD_BUS.addListener((RegisterMenuScreensEvent event) -> event.register(type, screen));
		//?} else if forge {
		/*IronCubeForge.MOD_BUS.addListener((FMLClientSetupEvent event) ->
			event.enqueueWork(() -> HandledScreens.register(type, screen)));
		*///?}
	}
}
