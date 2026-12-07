package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;

/**
 * Hooks screenshot capture to display a clean Pulse notification toast with the saved filename
 * and play an optional camera shutter click cue.
 */
public class ScreenshotPlus extends Module {
	public final BoolSetting showNotification = add(new BoolSetting("Show Notification", true));
	public final NumberSetting toastDuration = add(new NumberSetting("Toast Duration", 3.0, 1.0, 8.0, 0.5, "s")
			.visibleWhen(showNotification::isEnabled));
	public final BoolSetting soundCue = add(new BoolSetting("Camera Click Sound", true));
	public final ModeSetting soundStyle = add(new ModeSetting("Sound Style", "Shutter", "Shutter", "Click", "Chime")
			.visibleWhen(soundCue::isEnabled));
	public final BoolSetting hideChatMessage = add(new BoolSetting("Hide Chat Message", false));

	public ScreenshotPlus() {
		super("Screenshot Plus", "Pulse toast notification and sound cue on screenshots", Category.UTILITIES);
	}

	/** Called when Screenshot.grab reports a saved or failed screenshot (may run on an IO thread). */
	public void onScreenshotResult(Component result) {
		if (result == null) {
			return;
		}
		boolean failed = false;
		String detail = null;
		if (result.getContents() instanceof TranslatableContents tc) {
			String key = tc.getKey();
			failed = "screenshot.failure".equals(key);
			Object[] args = tc.getArgs();
			if (args != null && args.length > 0 && args[0] != null) {
				detail = args[0] instanceof Component c ? c.getString() : args[0].toString();
			}
		}
		if (detail == null || detail.isBlank()) {
			detail = extractFilename(result.getString());
		}
		final boolean isFailure = failed;
		final String message = detail;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		mc.execute(() -> handleOnClientThread(mc, message, isFailure));
	}

	private void handleOnClientThread(Minecraft mc, String message, boolean failed) {
		if (showNotification.isEnabled()) {
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				long durationMs = Math.round(toastDuration.get() * 1000.0);
				if (failed) {
					vc.notifications().push("Screenshot Failed", message, Notification.Type.ERROR, durationMs);
				} else {
					vc.notifications().push("Screenshot Saved", message, Notification.Type.SUCCESS, durationMs);
				}
			}
		}
		if (soundCue.isEnabled() && !failed) {
			playCameraCue(mc);
		}
	}

	private void playCameraCue(Minecraft mc) {
		SimpleSoundInstance sound = switch (soundStyle.get()) {
			case "Click" -> SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.35f);
			case "Chime" -> SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.25f, 0.7f);
			default -> SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, 1.6f, 0.65f);
		};
		mc.getSoundManager().play(sound);
	}

	/** Pure-Java fallback extractor for screenshot filenames from plain chat text. */
	public static String extractFilename(String rawMessage) {
		if (rawMessage == null || rawMessage.isBlank()) {
			return "screenshot.png";
		}
		String trimmed = rawMessage.trim();
		int idx = trimmed.lastIndexOf(' ');
		if (idx >= 0 && idx + 1 < trimmed.length()) {
			String tail = trimmed.substring(idx + 1);
			if (tail.endsWith(".png") || tail.endsWith(".jpg")) {
				return tail;
			}
		}
		return trimmed;
	}
}
