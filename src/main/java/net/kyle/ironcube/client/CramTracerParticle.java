package net.kyle.ironcube.client;

import net.kyle.ironcube.block.entity.CramGunBlockEntity;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;

/** A short-lived red dot drawn at full brightness, so the C-RAM tracers glow in the dark. */
public class CramTracerParticle extends SpriteBillboardParticle {
	private CramTracerParticle(ClientWorld world, double x, double y, double z, SpriteProvider sprites) {
		super(world, x, y, z);
		setSprite(sprites);
		scale = 0.18f;
		maxAge = CramGunBlockEntity.TRACER_TICKS;
	}

	@Override
	public ParticleTextureSheet getType() {
		return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	protected int getBrightness(float tickDelta) {
		return LightmapTextureManager.MAX_LIGHT_COORDINATE;
	}

	public static class Factory implements ParticleFactory<SimpleParticleType> {
		private final SpriteProvider sprites;

		public Factory(SpriteProvider sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
				double velocityX, double velocityY, double velocityZ) {
			return new CramTracerParticle(world, x, y, z, sprites);
		}
	}
}
