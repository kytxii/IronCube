package net.kyle.ironcube.client;

import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
//? if neoforge {
import net.minecraft.util.math.Box;
//?}

public class SamSiteRenderer extends GeoBlockRenderer<SamSiteBlockEntity> {
	public SamSiteRenderer() {
		super(new SamSiteModel());
	}

	//? if neoforge {
	/** The model is 2 blocks tall; don't cull it when only the top half is on screen. */
	@Override
	public Box getRenderBoundingBox(SamSiteBlockEntity samSite) {
		return new Box(samSite.getPos()).stretch(0, 1, 0);
	}
	//?}
}
