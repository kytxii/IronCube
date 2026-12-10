package net.kyle.ironcube.client;

import net.kyle.ironcube.block.entity.TurretBlockEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;

/** Points a turret's head bone (yaw) and gun bone (pitch) where its block entity has turned them. */
public abstract class TurretModel<T extends TurretBlockEntity & GeoBlockEntity> extends DefaultedBlockGeoModel<T> {
	private final String pitchBone;

	protected TurretModel(Identifier assetId, String pitchBone) {
		super(assetId);
		this.pitchBone = pitchBone;
	}

	@Override
	public void setCustomAnimations(T turret, long instanceId, AnimationState<T> state) {
		GeoBone head = getAnimationProcessor().getBone("head");
		GeoBone gun = getAnimationProcessor().getBone(pitchBone);
		if (head == null || gun == null) return;
		head.setRotY(turret.getHeadYaw(state.getPartialTick()));
		gun.setRotX(turret.getHeadPitch(state.getPartialTick()));
	}
}
