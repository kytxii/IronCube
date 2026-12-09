package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.entity.SamRocketEntity;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;

public class ModEntities {
	public static EntityType<SamRocketEntity> SAM_ROCKET;

	public static void register() {
		// Tracked every tick so clients see the homing curve; 8 chunks covers the rocket's full flight.
		SAM_ROCKET = PlatformRegistry.register(Registries.ENTITY_TYPE, IronCube.id("sam_rocket"),
			EntityType.Builder.<SamRocketEntity>create(SamRocketEntity::new, SpawnGroup.MISC)
				.dimensions(0.25f, 0.25f)
				.maxTrackingRange(8)
				.trackingTickInterval(1)
				.disableSaving()
				.build("sam_rocket"));
	}
}
