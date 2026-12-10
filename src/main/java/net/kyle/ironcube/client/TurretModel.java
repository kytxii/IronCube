package net.kyle.ironcube.client;

import net.kyle.ironcube.block.entity.TurretBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;

/**
 * Points a turret's head bone (yaw) and gun bone (pitch) at its locked target. With no target the
 * idle_scan animation drives both bones instead.
 */
public abstract class TurretModel<T extends TurretBlockEntity & GeoBlockEntity> extends DefaultedBlockGeoModel<T> {
	/** How fast the aim closes on the target; higher is snappier. */
	private static final float TURN_RATE = 8f;
	private final String pitchBone;

	protected TurretModel(Identifier assetId, String pitchBone) {
		super(assetId);
		this.pitchBone = pitchBone;
	}

	@Override
	public void setCustomAnimations(T turret, long instanceId, AnimationState<T> state) {
		GeoBone head = getAnimationProcessor().getBone("head");
		GeoBone gun = getAnimationProcessor().getBone(pitchBone);
		Entity target = turret.getTarget();
		if (head == null || gun == null || target == null) {
			turret.aim.reset();
			return;
		}
		// Bones live in model space: origin at the block's bottom centre, gun front facing -Z at rest.
		Vec3d aimPoint = target.getLerpedPos(state.getPartialTick()).add(0, target.getHeight() / 2, 0);
		Vec3d d = aimPoint.subtract(turret.getHeadPos());
		float yaw = (float) Math.atan2(-d.x, -d.z);
		float pitch = MathHelper.clamp((float) Math.atan2(d.y, d.horizontalLength()), 0, MathHelper.HALF_PI);

		turret.aim.follow(head.getRotY(), gun.getRotX(), yaw, pitch, TURN_RATE);
		head.setRotY(turret.aim.yaw);
		gun.setRotX(turret.aim.pitch);
	}
}
