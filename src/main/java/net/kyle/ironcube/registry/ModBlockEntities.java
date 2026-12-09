package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.entity.CramGunBlockEntity;
import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;

public class ModBlockEntities {
	public static BlockEntityType<SamSiteBlockEntity> SAM_SITE;
	public static BlockEntityType<CramGunBlockEntity> CRAM_GUN;

	public static void register() {
		SAM_SITE = PlatformRegistry.register(Registries.BLOCK_ENTITY_TYPE, IronCube.id("sam_site"),
			BlockEntityType.Builder.create(SamSiteBlockEntity::new, ModBlocks.SAM_SITE).build(null));
		CRAM_GUN = PlatformRegistry.register(Registries.BLOCK_ENTITY_TYPE, IronCube.id("cram_gun"),
			BlockEntityType.Builder.create(CramGunBlockEntity::new, ModBlocks.CRAM_GUN).build(null));
	}
}
