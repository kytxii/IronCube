package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
//? if fabric {
/*import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
*///?}

public class ModItemGroups {
	public static ItemGroup IRONCUBE;

	public static void register() {
		IRONCUBE = PlatformRegistry.register(Registries.ITEM_GROUP, IronCube.id("ironcube"),
			//? if fabric {
			/*FabricItemGroup.builder()
			*///?} else {
			ItemGroup.builder()
			//?}
				.displayName(Text.translatable("itemGroup.ironcube"))
				.icon(() -> new ItemStack(ModBlocks.SAM_SITE))
				.entries((context, entries) -> {
					entries.add(ModBlocks.SAM_SITE);
					entries.add(ModBlocks.CRAM_GUN);
					entries.add(ModItems.INTERCEPTOR_MISSILE);
					entries.add(ModItems.CRAM_ROUNDS);
				})
				.build());
	}
}
