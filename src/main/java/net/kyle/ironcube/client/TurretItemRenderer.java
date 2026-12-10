package net.kyle.ironcube.client;

import net.kyle.ironcube.item.TurretItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Draws a turret item with its block's geo model, texture and rest pose. */
public class TurretItemRenderer extends GeoItemRenderer<TurretItem> {
	public TurretItemRenderer(Identifier modelId) {
		super(new DefaultedBlockGeoModel<>(modelId));
	}
}
