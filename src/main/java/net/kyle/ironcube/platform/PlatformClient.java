package net.kyle.ironcube.platform;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
//? if fabric {
/*import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
*///?}
//? if neoforge {
import net.kyle.ironcube.platform.neoforge.IronCubeNeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}
//? if forge {
/*import net.kyle.ironcube.platform.forge.IronCubeForge;
import net.minecraftforge.client.event.EntityRenderersEvent;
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

	public static <T extends Entity> void registerEntityRenderer(EntityType<T> type, EntityRendererFactory<T> renderer) {
		//? if fabric {
		/*EntityRendererRegistry.register(type, renderer);
		*///?} else if neoforge {
		IronCubeNeoForge.MOD_BUS.addListener((EntityRenderersEvent.RegisterRenderers event) ->
			event.registerEntityRenderer(type, renderer));
		//?} else if forge {
		/*IronCubeForge.MOD_BUS.addListener((EntityRenderersEvent.RegisterRenderers event) ->
			event.registerEntityRenderer(type, renderer));
		*///?}
	}

	public static <T extends BlockEntity> void registerBlockEntityRenderer(
			BlockEntityType<T> type, BlockEntityRendererFactory<T> renderer) {
		//? if fabric {
		/*BlockEntityRendererFactories.register(type, renderer);
		*///?} else if neoforge {
		IronCubeNeoForge.MOD_BUS.addListener((EntityRenderersEvent.RegisterRenderers event) ->
			event.registerBlockEntityRenderer(type, renderer));
		//?} else if forge {
		/*IronCubeForge.MOD_BUS.addListener((EntityRenderersEvent.RegisterRenderers event) ->
			event.registerBlockEntityRenderer(type, renderer));
		*///?}
	}
}
