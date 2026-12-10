package net.kyle.ironcube.client;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.entity.CramGunBlockEntity;

public class CramGunModel extends TurretModel<CramGunBlockEntity> {
	public CramGunModel() {
		super(IronCube.id("cram_gun"), "gun");
	}
}
