//? if fabric {
/*package net.kyle.ironcube.platform.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.kyle.ironcube.client.TurretConfigScreen;

/^* Gives Mod Menu the config screen; only loaded when Mod Menu is installed. ^/
public class IronCubeModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return TurretConfigScreen::new;
	}
}
*///?}
