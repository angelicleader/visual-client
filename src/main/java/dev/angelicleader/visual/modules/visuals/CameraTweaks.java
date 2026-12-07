package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Custom third-person camera distance and optional camera wall-clipping bypass. */
public class CameraTweaks extends Module {
	public final NumberSetting distance = add(new NumberSetting("Distance", 4.0, 2.0, 10.0, 0.25));
	public final BoolSetting noClip = add(new BoolSetting("No Camera Clip", false));

	public CameraTweaks() {
		super("Camera Tweaks", "Custom third-person camera distance and no wall clip", Category.VISUALS);
	}

	/** Target third-person camera distance in blocks. */
	public float desiredDistance() {
		return distance.floatValue();
	}

	/** True when wall pushback clipping in third person should be skipped. */
	public boolean isNoClip() {
		return noClip.isEnabled();
	}

	/** Pure helper resolving the effective third-person distance given vanilla distance. */
	public static float resolveDistance(float configuredDistance, boolean enabled, float vanillaDistance) {
		if (!enabled) {
			return vanillaDistance;
		}
		return Math.max(2.0f, Math.min(10.0f, configuredDistance));
	}
}
