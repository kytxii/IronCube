package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.platform.PlatformMenus;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.kyle.ironcube.screen.SamSiteScreenHandler;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandlerType;

public class ModScreenHandlers {
	public static ScreenHandlerType<SamSiteScreenHandler> SAM_SITE;
	public static ScreenHandlerType<CramGunScreenHandler> CRAM_GUN;

	public static void register() {
		SAM_SITE = PlatformRegistry.register(Registries.SCREEN_HANDLER, IronCube.id("sam_site"),
			PlatformMenus.createType((syncId, inv, pos) -> new SamSiteScreenHandler(syncId, inv)));
		CRAM_GUN = PlatformRegistry.register(Registries.SCREEN_HANDLER, IronCube.id("cram_gun"),
			PlatformMenus.createType((syncId, inv, pos) -> new CramGunScreenHandler(syncId, inv)));
	}
}
