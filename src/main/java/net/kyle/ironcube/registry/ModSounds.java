package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
	public static SoundEvent SAM_ROCKET_FLIGHT;
	public static SoundEvent SAM_ROCKET_EXPLODE;
	public static SoundEvent SAM_SITE_LAUNCH;
	public static SoundEvent CRAM_GUN_SPIN_UP;
	public static SoundEvent CRAM_GUN_SHOOT;
	public static SoundEvent CRAM_GUN_IMPACT;

	public static void register() {
		SAM_ROCKET_FLIGHT = register("entity.sam_rocket.flight");
		SAM_ROCKET_EXPLODE = register("entity.sam_rocket.explode");
		SAM_SITE_LAUNCH = register("block.sam_site.launch");
		CRAM_GUN_SPIN_UP = register("block.cram_gun.spin_up");
		CRAM_GUN_SHOOT = register("block.cram_gun.shoot");
		CRAM_GUN_IMPACT = register("block.cram_gun.impact");
	}

	private static SoundEvent register(String path) {
		Identifier id = IronCube.id(path);
		return PlatformRegistry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}
}
