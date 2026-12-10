package net.kyle.ironcube.registry;

import net.kyle.ironcube.IronCube;
import net.kyle.ironcube.platform.PlatformRegistry;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;

public class ModParticles {
	public static SimpleParticleType CRAM_TRACER;

	public static void register() {
		// The constructor is protected, hence the anonymous subclass.
		CRAM_TRACER = PlatformRegistry.register(Registries.PARTICLE_TYPE, IronCube.id("cram_tracer"), new SimpleParticleType(true) {});
	}
}
