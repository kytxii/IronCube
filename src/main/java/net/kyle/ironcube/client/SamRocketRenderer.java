package net.kyle.ironcube.client;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.entity.SamRocketEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws the rocket model pointing along its flight direction. */
public class SamRocketRenderer extends GeoEntityRenderer<SamRocketEntity> {
	/** Half the 0.25-block hitbox: the model is centred on the hitbox, not on the entity's feet. */
	private static final float HITBOX_CENTER = 0.125f;

	public SamRocketRenderer(EntityRendererFactory.Context context) {
		super(context, new DefaultedEntityGeoModel<>(IronCube.id("sam_rocket"), false));
	}

	@Override
	protected void applyRotations(SamRocketEntity rocket, MatrixStack poseStack, float ageInTicks, float rotationYaw,
			float partialTick, float nativeScale) {
		super.applyRotations(rocket, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
		// The base class only yaws living entities, so finish the yaw to 180 - entity yaw, then pitch.
		float yaw = MathHelper.lerpAngleDegrees(partialTick, rocket.prevYaw, rocket.getYaw());
		poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotationYaw - yaw));
		poseStack.translate(0, HITBOX_CENTER, 0);
		poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-MathHelper.lerp(partialTick, rocket.prevPitch, rocket.getPitch())));
	}
}
