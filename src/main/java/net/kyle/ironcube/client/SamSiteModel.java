package net.kyle.ironcube.client;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.block.entity.SamSiteBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;

/**
 * Points the head (yaw) and launcher (pitch) at the locked target. With no target the
 * idle_scan animation drives both bones instead.
 */
public class SamSiteModel extends DefaultedBlockGeoModel<SamSiteBlockEntity> {
	/** How fast the aim closes on the target; higher is snappier. */
	private static final float TURN_RATE = 8f;

	public SamSiteModel() {
		super(IronCube.id("sam_site"));
	}

	@Override
	public void setCustomAnimations(SamSiteBlockEntity samSite, long instanceId, AnimationState<SamSiteBlockEntity> state) {
		GeoBone head = getAnimationProcessor().getBone("head");
		GeoBone launcher = getAnimationProcessor().getBone("launcher");
		Entity target = samSite.getTarget();
		if (head == null || launcher == null || target == null) {
			samSite.aim.reset();
			return;
		}
		// Bones live in model space: origin at the block's bottom centre, pod front facing -Z at rest.
		Vec3d aimPoint = target.getLerpedPos(state.getPartialTick()).add(0, target.getHeight() / 2, 0);
		Vec3d d = aimPoint.subtract(samSite.getHeadPos());
		float yaw = (float) Math.atan2(-d.x, -d.z);
		float pitch = MathHelper.clamp((float) Math.atan2(d.y, d.horizontalLength()), 0, MathHelper.HALF_PI);

		samSite.aim.follow(head.getRotY(), launcher.getRotX(), yaw, pitch, TURN_RATE);
		head.setRotY(samSite.aim.yaw);
		launcher.setRotX(samSite.aim.pitch);
	}
}
