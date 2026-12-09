package net.kyle.ironcube.client;

import net.kyle.ironcube.entity.SamRocketEntity;
import net.kyle.ironcube.registry.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;

/** Loops the flight whoosh at the rocket's position until it is gone. */
public class SamRocketSoundInstance extends MovingSoundInstance {
	private final SamRocketEntity rocket;

	private SamRocketSoundInstance(SamRocketEntity rocket) {
		super(ModSounds.SAM_ROCKET_FLIGHT, SoundCategory.NEUTRAL, SoundInstance.createRandom());
		this.rocket = rocket;
		this.repeat = true;
		// Loudness and range come from sounds.json (volume and attenuation_distance).
		this.volume = 1;
		updatePosition();
	}

	public static void start(SamRocketEntity rocket) {
		MinecraftClient.getInstance().getSoundManager().play(new SamRocketSoundInstance(rocket));
	}

	@Override
	public void tick() {
		if (rocket.isRemoved()) {
			setDone();
			return;
		}
		updatePosition();
	}

	private void updatePosition() {
		this.x = rocket.getX();
		this.y = rocket.getY();
		this.z = rocket.getZ();
	}
}
