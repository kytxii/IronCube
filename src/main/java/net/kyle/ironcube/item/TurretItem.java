package net.kyle.ironcube.item;

import net.kyle.ironcube.client.TurretItemRenderer;
import net.minecraft.block.Block;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;

/** Block item that draws a turret's geo model in hand and in the inventory. */
public class TurretItem extends BlockItem implements GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final Identifier modelId;

	/** modelId names the geo model, texture and animation files, like "sam_site". */
	public TurretItem(Block block, Settings settings, Identifier modelId) {
		super(block, settings);
		this.modelId = modelId;
	}

	/** Only called on the client, so the renderer classes stay out of a dedicated server. */
	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private TurretItemRenderer renderer;

			@Override
			public BuiltinModelItemRenderer getGeoItemRenderer() {
				if (renderer == null) renderer = new TurretItemRenderer(modelId);
				return renderer;
			}
		});
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
