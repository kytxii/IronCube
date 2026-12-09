package net.kyle.ironcube.client;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.item.SamSiteItem;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Draws the item with the block's geo model, texture and rest pose. */
public class SamSiteItemRenderer extends GeoItemRenderer<SamSiteItem> {
	public SamSiteItemRenderer() {
		super(new DefaultedBlockGeoModel<>(IronCube.id("sam_site")));
	}
}
