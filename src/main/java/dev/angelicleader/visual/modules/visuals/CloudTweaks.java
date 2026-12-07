package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.CloudStatus;

/** Customizes client-side clouds: hide clouds, force style, shift altitude, drift speed, range, or tint color & opacity. */
public class CloudTweaks extends Module {
	private static final int FALLBACK_ACCENT = 0xFF8E7DFF;

	public final BoolSetting hideClouds = add(new BoolSetting("Hide Clouds", false));
	public final ModeSetting cloudStyle = add(new ModeSetting("Cloud Style", "Vanilla", "Vanilla", "Fancy", "Fast")
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final BoolSetting absoluteHeight = add(new BoolSetting("Fixed Altitude", false)
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final NumberSetting heightOffset = add(new NumberSetting("Height Offset", 0, -128, 128, 4)
			.visibleWhen(() -> !hideClouds.isEnabled() && !absoluteHeight.isEnabled()));
	public final NumberSetting fixedHeight = add(new NumberSetting("Cloud Altitude", 192, 64, 320, 8)
			.visibleWhen(() -> !hideClouds.isEnabled() && absoluteHeight.isEnabled()));
	public final NumberSetting driftSpeed = add(new NumberSetting("Drift Speed", 1.0, 0.0, 5.0, 0.25, "x")
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final NumberSetting rangeScale = add(new NumberSetting("Range Scale", 100, 25, 200, 25, "%")
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final BoolSetting customColor = add(new BoolSetting("Custom Color", false)
			.visibleWhen(() -> !hideClouds.isEnabled()));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow Clouds", false)
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled()));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 5.0, 0.1, "x")
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled() && rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true)
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled() && !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFD8C8FF)
			.visibleWhen(() -> !hideClouds.isEnabled() && customColor.isEnabled() && !rainbow.isEnabled() && !useAccent.isEnabled()));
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

	public CloudStatus adjustStatus(CloudStatus vanilla) {
		return switch (cloudStyle.get()) {
			case "Fancy" -> CloudStatus.FANCY;
			case "Fast" -> CloudStatus.FAST;
			default -> vanilla;
		};
	}

	public float adjustHeight(float vanillaHeight) {
		if (absoluteHeight.isEnabled()) {
			return fixedHeight.floatValue();
		}
		return vanillaHeight + heightOffset.floatValue();
	}

	public int adjustRange(int vanillaRange) {
		return Math.max(2, Math.round(vanillaRange * (rangeScale.floatValue() / 100.0f)));
	}

	public long adjustGameTime(long vanillaGameTime) {
		double spd = driftSpeed.get();
		if (Math.abs(spd - 1.0) < 1e-4) {
			return vanillaGameTime;
		}
		return Math.round(vanillaGameTime * spd);
	}

	public int adjustColor(int vanillaArgb) {
		float alphaMul = opacity.floatValue() / 100.0f;
		if (!customColor.isEnabled()) {
			return tintArgb(vanillaArgb, vanillaArgb, 0.0f, alphaMul);
		}
		int target;
		if (rainbow.isEnabled()) {
			float hue = (float) ((System.currentTimeMillis() * 0.00012 * rainbowSpeed.get()) % 1.0);
			target = SkyColor.hsbToRgb(hue, 0.65f, 1.0f);
		} else {
			target = useAccent.isEnabled() ? resolveAccent() : color.argb();
		}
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
