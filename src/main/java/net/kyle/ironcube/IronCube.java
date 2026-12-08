package net.kyle.ironcube;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common mod setup, called by each loader's entrypoint. */
public class IronCube {
	public static final String MOD_ID = "ironcube";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static void init() {
		LOGGER.info("IronCube SAM site initialising");
	}
}
