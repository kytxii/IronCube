package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.SamSiteBlock;
import net.kyle.ironcube.block.CramGunBlock;
import net.kyle.ironcube.block.TurretTopBlock;
import net.kyle.ironcube.item.TurretItem;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import java.util.function.Function;

public class ModBlocks {
	public static final Block SAM_SITE = registerBlock("sam_site",
		new SamSiteBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()), block -> new TurretItem(block, new Item.Settings(), IronCube.id("sam_site")));
	public static final Block SAM_SITE_TOP = PlatformRegistry.register(Registries.BLOCK, IronCube.id("sam_site_top"),
		new TurretTopBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque().dropsNothing(), () -> SAM_SITE));
	public static final Block CRAM_GUN = registerBlock("cram_gun",
		new CramGunBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()), block -> new TurretItem(block, new Item.Settings(), IronCube.id("cram_gun")));
	public static final Block CRAM_GUN_TOP = PlatformRegistry.register(Registries.BLOCK, IronCube.id("cram_gun_top"),
		new TurretTopBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque().dropsNothing(), () -> CRAM_GUN));

	private static Block registerBlock(String name, Block block, Function<Block, Item> item) {
		PlatformRegistry.register(Registries.ITEM, IronCube.id(name), item.apply(block));
		return PlatformRegistry.register(Registries.BLOCK, IronCube.id(name), block);
	}

	public static void register() {
		PlatformRegistry.addToFunctionalGroup(SAM_SITE);
		PlatformRegistry.addToFunctionalGroup(CRAM_GUN);
	}
}
