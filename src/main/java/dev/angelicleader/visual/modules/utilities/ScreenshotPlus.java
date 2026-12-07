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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Hooks screenshot capture to display a clean Pulse notification toast with the saved filename,
 * optional resolution badge, clipboard copy, and customizable camera shutter sound cue.
 */
public class ScreenshotPlus extends Module {
	public final BoolSetting showNotification = add(new BoolSetting("Show Notification", true));
	public final NumberSetting toastDuration = add(new NumberSetting("Toast Duration", 3.0, 1.0, 8.0, 0.5, "s")
			.visibleWhen(showNotification::isEnabled));
	public final BoolSetting notifyOnFailure = add(new BoolSetting("Notify on Failure", true)
			.visibleWhen(showNotification::isEnabled));
	public final BoolSetting showResolution = add(new BoolSetting("Show Resolution", false)
			.visibleWhen(showNotification::isEnabled));
	public final BoolSetting compactLabel = add(new BoolSetting("Compact Label", false)
			.visibleWhen(showNotification::isEnabled));
	public final BoolSetting soundCue = add(new BoolSetting("Camera Click Sound", true));
	public final ModeSetting soundStyle = add(new ModeSetting("Sound Style", "Shutter", "Shutter", "Click", "Chime", "Level Up")
			.visibleWhen(soundCue::isEnabled));
	public final NumberSetting soundVolume = add(new NumberSetting("Sound Volume", 70, 10, 100, 5, "%")
			.visibleWhen(soundCue::isEnabled));
	public final NumberSetting soundPitch = add(new NumberSetting("Sound Pitch", 1.35, 0.5, 2.0, 0.05)
			.visibleWhen(soundCue::isEnabled));
	public final BoolSetting copyFilename = add(new BoolSetting("Copy Name to Clipboard", false));
	public final BoolSetting hideChatMessage = add(new BoolSetting("Hide Chat Message", false));

	public ScreenshotPlus() {
		super("Screenshot Plus", "Pulse toast notification and sound cue on screenshots", Category.UTILITIES);
	}

	/** Pure helper formatting the screenshot toast body respecting compact/resolution toggles. */
	public String formatToastBody(String filename, int width, int height) {
		String base = filename == null || filename.isBlank() ? "screenshot.png" : filename.trim();
		if (compactLabel.isEnabled() && base.endsWith(".png")) {
			base = base.substring(0, base.length() - 4);
		}
		if (showResolution.isEnabled() && width > 0 && height > 0) {
			return base + " (" + width + "x" + height + ")";
		}
		return base;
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
		if (showNotification.isEnabled() && (!failed || notifyOnFailure.isEnabled())) {
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				long durationMs = Math.round(toastDuration.get() * 1000.0);
				if (failed) {
					vc.notifications().push("Screenshot Failed", message, Notification.Type.ERROR, durationMs);
				} else {
					int w = mc.getWindow() != null ? mc.getWindow().getWidth() : 0;
					int h = mc.getWindow() != null ? mc.getWindow().getHeight() : 0;
					vc.notifications().push("Screenshot Saved", formatToastBody(message, w, h), Notification.Type.SUCCESS, durationMs);
				}
			}
		}
		if (!failed && copyFilename.isEnabled() && mc.keyboardHandler != null) {
			mc.keyboardHandler.setClipboard(message);
		}
		if (soundCue.isEnabled() && !failed) {
			playCameraCue(mc);
		}
	}

	private void playCameraCue(Minecraft mc) {
		if (mc.getSoundManager() == null) {
			return;
		}
		SoundEvent event = switch (soundStyle.get()) {
			case "Click" -> SoundEvents.UI_BUTTON_CLICK.value();
			case "Chime" -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case "Level Up" -> SoundEvents.PLAYER_LEVELUP;
			default -> SoundEvents.LEVER_CLICK;
		};
		float vol = soundVolume.floatValue() / 100.0f;
		float pitch = soundPitch.floatValue();
		mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, vol));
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
