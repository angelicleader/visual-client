package dev.angelicleader.visual.modules;

import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.utilities.ChatAlerts;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import dev.angelicleader.visual.modules.visuals.CustomHitboxes;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** Registers and wires the 10 Visual World, Entity, Camera & QoL Utility modules. */
public final class VisualsWorldBatch {
	private static boolean eventsInitialized;

	private VisualsWorldBatch() {
	}

	/** Registers all 10 modules (disabled by default). */
	public static void registerAll(ModuleManager modules) {
		modules.register(new SkyColor());
		modules.register(new CloudTweaks());
		modules.register(new SmoothCamera());
		modules.register(new EntityScale());
		modules.register(new FlatItems());
		modules.register(new ItemSway());
		modules.register(new CustomHitboxes());
		modules.register(new SoundMuffler());
		modules.register(new ScreenshotPlus());
		modules.register(new ChatAlerts());
	}

	/** Registers client Fabric events required by this batch (ChatAlerts incoming message listeners). */
	public static void initEvents(ModuleManager modules) {
		if (eventsInitialized) {
			return;
		}
		eventsInitialized = true;
		ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
			ChatAlerts alerts = modules.get(ChatAlerts.class);
			if (alerts != null && alerts.isEnabled() && message != null) {
				String senderName = sender != null ? sender.name() : null;
				alerts.onIncomingMessage(message.getString(), senderName);
			}
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay || message == null) {
				return;
			}
			ChatAlerts alerts = modules.get(ChatAlerts.class);
			if (alerts != null && alerts.isEnabled()) {
				alerts.onIncomingMessage(message.getString(), null);
			}
		});
	}

	/** Submits world-space visual geometry for this batch during LevelRenderer.submitFeatures. */
	public static void submitWorld(SubmitNodeCollector collector, CameraRenderState camera) {
		CustomHitboxes hitboxes = ModuleHooks.active(CustomHitboxes.class);
		if (hitboxes != null) {
			hitboxes.submit(collector, camera);
		}
	}
}
