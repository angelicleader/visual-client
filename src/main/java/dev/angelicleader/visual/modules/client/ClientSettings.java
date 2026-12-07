package dev.angelicleader.visual.modules.client;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Global look and behaviour (the gear button of the ClickGUI). Always on. */
public class ClientSettings extends Module {
	/** Accent presets shown as swatches, as in the reference client. */
	/** Accent dots in the order of the reference: red, orange, mint, cyan, blue, violet, magenta, pink. */
	/** Accent dots in the order of the reference frame 06:56: red, yellow, green, cyan, violet, indigo, pink. */
	public static final int[] ACCENT_PRESETS = {
			0xFFF0626E, 0xFFF2E46B, 0xFF6EE07A, 0xFF5EC4E6, 0xFF8E6CF0, 0xFF6549DB, 0xFFE07AE8
	};

	public final NumberSetting uiScale = add(new NumberSetting("UI Scale", 1.2, 0.8, 1.6, 0.1));
	public final ColorSetting accent = add(new ColorSetting("Accent Color", 0xFF6549DB));
	public final ColorSetting clientColor = add(new ColorSetting("Client Color", 0xFFFFE135));
	public final BoolSetting menuBlur = add(new BoolSetting("Menu Blur", true));
	public final BoolSetting hudBlur = add(new BoolSetting("HUD Blur", true));
	public final NumberSetting panelOpacity = add(new NumberSetting("Panel Opacity", 96, 40, 100, 1, "%"));
	public final BoolSetting toggleNotifications = add(new BoolSetting("Toggle Notifications", true));
	public final BoolSetting preferVulkan = add(new BoolSetting("Prefer Vulkan", true));
	public final BoolSetting liquidGlassGui = add(new BoolSetting("Liquid Glass", false));
	public final BoolSetting liquidGlassHud = add(new BoolSetting("Glass HUD", true).visibleWhen(liquidGlassGui::isEnabled));
	public final NumberSetting glassOpacity = add(new NumberSetting("Glass Opacity", 32, 0, 90, 2, "%").visibleWhen(liquidGlassGui::isEnabled));
	public final NumberSetting glassBlur = add(new NumberSetting("Glass Blur", 75, 0, 100, 5, "%").visibleWhen(liquidGlassGui::isEnabled));

	public ClientSettings() {
		super("Client", "Accent colour, UI scale, blur and graphics backend", Category.UTILITIES);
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
