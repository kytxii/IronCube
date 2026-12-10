package net.kyle.ironcube;

import net.kyle.ironcube.platform.PlatformPaths;
import net.kyle.ironcube.screen.TurretSettings;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Which target kinds the server lets turrets use, kept in config/ironcube.properties and editable from the mod list. */
public final class TurretConfig {
	/** Keys in TurretSettings order: phantoms, hostiles, players. */
	private static final String[] KEYS = {"allowPhantoms", "allowHostiles", "allowPlayers"};
	private static final boolean[] ALLOWED = {true, true, true};
	private static final String TEMPLATE = """
		# Which targets turrets may use. false forbids that kind for every turret.
		# Restart to apply changes made here by hand.
		allowPhantoms=%s
		allowHostiles=%s
		allowPlayers=%s
		""";

	private TurretConfig() {
	}

	/** kind is TurretSettings.PHANTOMS, HOSTILES or PLAYERS. */
	public static boolean isAllowed(int kind) {
		return ALLOWED[kind];
	}

	/** Changes one kind from the config screen, applying at once and saving the file. */
	public static void setAllowed(int kind, boolean allowed) {
		ALLOWED[kind] = allowed;
		try {
			save();
		} catch (IOException e) {
			IronCube.LOGGER.error("Could not save {}", getFile(), e);
		}
	}

	private static Path getFile() {
		return PlatformPaths.getConfigDir().resolve(IronCube.MOD_ID + ".properties");
	}

	private static void save() throws IOException {
		Files.createDirectories(getFile().getParent());
		Files.writeString(getFile(), TEMPLATE.formatted(ALLOWED[0], ALLOWED[1], ALLOWED[2]));
	}

	/** Reads the file, writing it with everything allowed first if it is missing. */
	public static void load() {
		Path file = getFile();
		try {
			if (Files.notExists(file)) save();
			Properties properties = new Properties();
			try (Reader reader = Files.newBufferedReader(file)) {
				properties.load(reader);
			}
			for (int kind = TurretSettings.PHANTOMS; kind <= TurretSettings.PLAYERS; kind++) {
				ALLOWED[kind] = Boolean.parseBoolean(properties.getProperty(KEYS[kind], "true").trim());
			}
		} catch (IOException e) {
			IronCube.LOGGER.error("Could not read {}, allowing every turret target", file, e);
		}
	}
}
