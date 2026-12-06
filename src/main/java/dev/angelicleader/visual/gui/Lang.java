package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;

import java.util.Map;

/**
 * Interface strings. The client UI is English only: every visible string (tabs, module names, setting labels,
 * captions, HUD headers) goes through here so a translation can be plugged in at one place later.
 */
public final class Lang {
	private static final Map<String, String> CAPTIONS = Map.of(
			"UI Scale", "Change the client interface scale.",
			"Accent Color", "Pick the main accent colour of the interface.",
			"Client Color", "Pick the colour of client elements and visual effects.",
			"HUD Blur", "Blurs the frame under menu windows and HUD elements - each can be turned off separately.",
			"Panel Opacity", "Background opacity of windows."
	);

	private Lang() {
	}

	/** Grey caption under a setting, or null. */
	public static String caption(String settingName) {
		return CAPTIONS.get(settingName);
	}

	public static String t(String english) {
		return english;
	}

	public static String tab(Category c) {
		return c.displayName();
	}

	public static String name(Module m) {
		return m.getName();
	}

	/** Title of a module's settings popup. */
	public static String settingsTitle(Module m) {
		return m.getName() + " Settings";
	}

	public static String description(Module m) {
		return m.getDescription();
	}

	public static String mode(String value) {
		return value;
	}
}
