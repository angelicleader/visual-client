package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Stretches the world view to another aspect ratio (like a stretched resolution); GUI stays as is. */
public class AspectRatio extends Module {
	public final ModeSetting preset = add(new ModeSetting("Preset", "4:3", "4:3", "5:4", "16:10", "16:9", "21:9", "1:1", "Custom"));
	public final NumberSetting custom = add(new NumberSetting("Ratio", 1.33, 0.5, 3.0, 0.01).visibleWhen(() -> preset.is("Custom")));
	public final NumberSetting strength = add(new NumberSetting("Blend", 100, 0, 100, 5, "%"));
	public final NumberSetting fovCompensation = add(new NumberSetting("FOV Offset", 0, -20, 20, 1, "°"));
	public final BoolSetting verticalStretch = add(new BoolSetting("Vertical Mode", false));
	public final BoolSetting firstPersonOnly = add(new BoolSetting("First Person Only", false));
	public final BoolSetting disableWhenZooming = add(new BoolSetting("Disable on Zoom", false));
	public final BoolSetting wideFrustum = add(new BoolSetting("Wide Frustum Culling", true));

	public AspectRatio() {
		super("Aspect Ratio", "Stretches the world view to another ratio", Category.VISUALS);
	}

	public float ratio() {
		return switch (preset.get()) {
			case "4:3" -> 4f / 3f;
			case "5:4" -> 5f / 4f;
			case "16:10" -> 16f / 10f;
			case "16:9" -> 16f / 9f;
			case "21:9" -> 21f / 9f;
			case "1:1" -> 1f;
			default -> custom.floatValue();
		};
	}

	/** Computes blended effective aspect ratio given the native window aspect ratio. */
	public float effectiveRatio(float nativeAspect) {
		float target = ratio();
		if (verticalStretch.isEnabled() && target > 0.01f) {
			target = (nativeAspect * nativeAspect) / target;
		}
		float blend = strength.floatValue() / 100f;
		return Math.max(0.25f, nativeAspect + (target - nativeAspect) * blend);
	}

	/** Adjusts camera FOV with compensation clamped to safe bounds. */
	public float adjustedFov(float baseFov) {
		return Math.max(20f, Math.min(150f, baseFov + fovCompensation.floatValue()));
	}
}
