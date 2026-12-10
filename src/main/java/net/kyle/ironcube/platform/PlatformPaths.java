package net.kyle.ironcube.platform;

import java.nio.file.Path;
//? if fabric {
/*import net.fabricmc.loader.api.FabricLoader;
*///?}
//? if neoforge {
import net.neoforged.fml.loading.FMLPaths;
//?}
//? if forge {
/*import net.minecraftforge.fml.loading.FMLPaths;
*///?}

/** Loader-specific folders. */
public class PlatformPaths {
	public static Path getConfigDir() {
		//? if fabric {
		/*return FabricLoader.getInstance().getConfigDir();
		*///?} else {
		return FMLPaths.CONFIGDIR.get();
		//?}
	}
}
