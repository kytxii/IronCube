package net.kyle.ironcube.client;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.entity.SamSiteBlockEntity;

public class SamSiteModel extends TurretModel<SamSiteBlockEntity> {
	public SamSiteModel() {
		super(IronCube.id("sam_site"), "launcher");
	}
}
