package net.kyle.ironcube;

import net.kyle.ironcube.client.CramGunRenderer;
import net.kyle.ironcube.client.CramTracerParticle;
import net.kyle.ironcube.client.SamRocketRenderer;
import net.kyle.ironcube.client.SamSiteRenderer;
import net.kyle.ironcube.platform.PlatformClient;
import net.kyle.ironcube.registry.ModBlockEntities;
import net.kyle.ironcube.registry.ModEntities;
import net.kyle.ironcube.registry.ModParticles;
import net.kyle.ironcube.registry.ModScreenHandlers;
import net.kyle.ironcube.screen.AmmoScreen;
import net.kyle.ironcube.screen.CramGunScreenHandler;
import net.kyle.ironcube.screen.SamSiteScreenHandler;

/** Common client setup, called by each loader's client entrypoint. */
public class IronCubeClient {
	public static void init() {
		PlatformClient.registerScreen(ModScreenHandlers.SAM_SITE, AmmoScreen<SamSiteScreenHandler>::new);
		PlatformClient.registerScreen(ModScreenHandlers.CRAM_GUN, AmmoScreen<CramGunScreenHandler>::new);
		PlatformClient.registerParticle(ModParticles.CRAM_TRACER, CramTracerParticle.Factory::new);
		PlatformClient.registerEntityRenderer(ModEntities.SAM_ROCKET, SamRocketRenderer::new);
		PlatformClient.registerBlockEntityRenderer(ModBlockEntities.SAM_SITE, context -> new SamSiteRenderer());
		PlatformClient.registerBlockEntityRenderer(ModBlockEntities.CRAM_GUN, context -> new CramGunRenderer());
	}
}
