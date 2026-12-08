package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.SamSiteBlock;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;

public class ModBlocks {
	public static final Block SAM_SITE = registerBlock("sam_site",
		new SamSiteBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)));

	private static Block registerBlock(String name, Block block) {
		PlatformRegistry.register(Registries.ITEM, IronCube.id(name), new BlockItem(block, new Item.Settings()));
		return PlatformRegistry.register(Registries.BLOCK, IronCube.id(name), block);
	}

	public static void register() {
		PlatformRegistry.addToFunctionalGroup(SAM_SITE);
	}
}
