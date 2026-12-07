package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;

/** Customizes client-side clouds: hide clouds, shift cloud altitude, or tint cloud color and opacity. */
public class CloudTweaks extends Module {
	private static final int FALLBACK_ACCENT = 0xFF8E7DFF;

	public final BoolSetting hideClouds = add(new BoolSetting("Hide Clouds", false));
	public final NumberSetting heightOffset = add(new NumberSetting("Height Offset", 0, -128, 128, 4)
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final BoolSetting customColor = add(new BoolSetting("Custom Color", false)
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true)
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFD8C8FF)
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled() && !useAccent.isEnabled()));
	public final NumberSetting tintStrength = add(new NumberSetting("Tint Strength", 75, 10, 100, 5, "%")
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled()));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 100, 10, 100, 5, "%")
			.visibleWhen(() -> !hideClouds.isEnabled()));

	public CloudTweaks() {
		super("Cloud Tweaks", "Hide clouds, shift height or tint cloud color", Category.VISUALS);
	}

	public boolean hidesClouds() {
		return hideClouds.isEnabled();
	}

	public float adjustHeight(float vanillaHeight) {
		return vanillaHeight + heightOffset.floatValue();
	}

	public int adjustColor(int vanillaArgb) {
		float alphaMul = opacity.floatValue() / 100.0f;
		if (!customColor.isEnabled()) {
			return tintArgb(vanillaArgb, vanillaArgb, 0.0f, alphaMul);
		}
		int target = useAccent.isEnabled() ? resolveAccent() : color.argb();
		return tintArgb(vanillaArgb, target, tintStrength.floatValue() / 100.0f, alphaMul);
	}

	/** Pure-Java ARGB tint + opacity multiplier used by CloudRenderer.prepare. */
	public static int tintArgb(int vanillaArgb, int targetRgb, float strength, float opacityMul) {
		float k = Math.max(0.0f, Math.min(1.0f, strength));
		float op = Math.max(0.0f, Math.min(1.0f, opacityMul));
		int a = Math.round(ColorUtil.alpha(vanillaArgb) * op);
		int r = Math.round(ColorUtil.red(vanillaArgb) + (ColorUtil.red(targetRgb) - ColorUtil.red(vanillaArgb)) * k);
		int g = Math.round(ColorUtil.green(vanillaArgb) + (ColorUtil.green(targetRgb) - ColorUtil.green(vanillaArgb)) * k);
		int b = Math.round(ColorUtil.blue(vanillaArgb) + (ColorUtil.blue(targetRgb) - ColorUtil.blue(vanillaArgb)) * k);
		return ColorUtil.argb(a, r, g, b);
	}

	private static int resolveAccent() {
		return VisualClient.get() != null ? Theme.accent() : FALLBACK_ACCENT;
	}
}
