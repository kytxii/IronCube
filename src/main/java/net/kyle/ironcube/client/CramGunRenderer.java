package net.kyle.ironcube.client;

import net.kyle.ironcube.block.entity.CramGunBlockEntity;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
//? if neoforge {
import net.minecraft.util.math.Box;
//?}

public class CramGunRenderer extends GeoBlockRenderer<CramGunBlockEntity> {
	public CramGunRenderer() {
		super(new CramGunModel());
	}

	//? if neoforge {
	/** The model is 3 blocks tall; don't cull it when only the upper blocks are on screen. */
	@Override
	public Box getRenderBoundingBox(CramGunBlockEntity cramGun) {
		return new Box(cramGun.getPos()).stretch(0, 2, 0);
	}
	//?}
}
