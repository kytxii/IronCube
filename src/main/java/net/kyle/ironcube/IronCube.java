package net.kyle.ironcube;

import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModBlocks;
import net.kyle.ironcube.registry.ModEntities;
import net.kyle.ironcube.registry.ModItemGroups;
import net.kyle.ironcube.registry.ModItems;
import net.kyle.ironcube.registry.ModParticles;
import net.kyle.ironcube.registry.ModSounds;
import net.kyle.ironcube.registry.ModScreenHandlers;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common mod setup, called by each loader's entrypoint. */
public class IronCube {
	public static final String MOD_ID = "ironcube";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	public static void init() {
		LOGGER.info("IronCube SAM site initialising");
		TurretConfig.load();
		ModBlocks.register();
		ModItems.register();
		ModItemGroups.register();
		ModBlockEntities.register();
		ModEntities.register();
		ModSounds.register();
		ModParticles.register();
		ModScreenHandlers.register();
	}
}
