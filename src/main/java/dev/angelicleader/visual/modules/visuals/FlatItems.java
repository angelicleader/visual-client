package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Customizes dropped item entities in world: toggle bobbing, adjust spin speed, visual scale and flat mode. */
public class FlatItems extends Module {
	public final BoolSetting bobbing = add(new BoolSetting("Bobbing", false));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.5, 0.0, 4.0, 0.1, "x"));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05, "x"));
	public final BoolSetting layFlat = add(new BoolSetting("Lay Flat", false));

	public FlatItems() {
		super("Item Spin", "Customize dropped item bobbing, spin speed and scale", Category.VISUALS);
	}

	public boolean shouldBob() {
		return bobbing.isEnabled();
	}

	public float itemScale() {
		return scale.floatValue();
	}

	public boolean isLayFlat() {
		return layFlat.isEnabled();
	}

	/** Computes dropped item Y-axis spin angle in radians matching vanilla {@code ItemEntity.getSpin} scaled by speed. */
	public float computeSpin(float ageInTicks, float bobOffset) {
		return computeSpin(ageInTicks, bobOffset, spinSpeed.floatValue());
	}

	public static float computeSpin(float ageInTicks, float bobOffset, float speedMultiplier) {
		if (speedMultiplier <= 0.0f) {
			return bobOffset;
		}
		return (ageInTicks * speedMultiplier) / 20.0f + bobOffset;
	}
}
