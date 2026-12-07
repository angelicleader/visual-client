package dev.angelicleader.visual.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** Keeps all Minecraft client GameTests permanently silent from startup through teardown. */
public final class GameTestAudio implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientLifecycleEvents.CLIENT_STARTED.register(GameTestAudio::mute);
	}

	static void mute(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			mute(mc);
			if (mc.options.getSoundSourceVolume(SoundSource.MASTER) != 0.0f) {
				throw new AssertionError("GameTest MASTER volume was not muted");
			}
		});
	}

	static void mute(Minecraft mc) {
		if (mc == null || mc.options == null) {
			return;
		}
		for (SoundSource source : SoundSource.values()) {
			mc.options.getSoundSourceOptionInstance(source).set(0.0);
		}
		if (mc.getSoundManager() != null) {
			for (SoundSource source : SoundSource.values()) {
				mc.getSoundManager().updateCategoryVolume(source, 0.0f);
			}
			mc.getSoundManager().stop();
		}
		if (mc.getMusicManager() != null) {
			mc.getMusicManager().stopPlaying();
		}
	}
}
