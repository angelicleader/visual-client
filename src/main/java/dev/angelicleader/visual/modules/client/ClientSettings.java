package dev.angelicleader.visual.modules.client;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Global look and behaviour (the gear button of the ClickGUI). Always on. */
public class ClientSettings extends Module {
	/** Accent presets shown as swatches, as in the reference client. */
	/** Accent dots in the order of the reference: red, orange, mint, cyan, blue, violet, magenta, pink. */
	public static final int[] ACCENT_PRESETS = {
			0xFFFF4D5E, 0xFFFF9F43, 0xFF55E6A5, 0xFF38D9F5, 0xFF389BFF, 0xFF6C5CE7, 0xFFD45CF0, 0xFFFF6FAE
	};

	public final ModeSetting language = add(new ModeSetting("Language", "Русский", "Русский", "English"));
	public final NumberSetting uiScale = add(new NumberSetting("UI Scale", 1.2, 0.8, 1.6, 0.1));
	public final ColorSetting accent = add(new ColorSetting("Accent Color", 0xFF6C5CE7));
	public final BoolSetting clientColorOn = add(new BoolSetting("Client Color", false));
	public final ColorSetting clientColor = add(new ColorSetting("Client Color Value", 0xFFFFEE00).visibleWhen(() -> false));
	public final BoolSetting menuBlur = add(new BoolSetting("Menu Blur", true));
	public final NumberSetting panelOpacity = add(new NumberSetting("Panel Opacity", 90, 40, 100, 1, "%"));
	public final BoolSetting toggleNotifications = add(new BoolSetting("Toggle Notifications", true));
	public final BoolSetting preferVulkan = add(new BoolSetting("Prefer Vulkan", true));

	public ClientSettings() {
		super("Client", "Accent colour, UI scale, blur and graphics backend", Category.UTILITIES);
		setDescriptionRu("Цвет акцента, масштаб, размытие и графический API");
		setEnabled(true);
	}

	@Override
	public void setEnabled(boolean enabled) {
		super.setEnabled(true);
	}

	@Override
	public boolean isVisibleInArrayList() {
		return false;
	}
}
