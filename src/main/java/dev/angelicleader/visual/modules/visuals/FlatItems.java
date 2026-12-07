package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Customizes dropped item entities in world: bobbing amplitude, spin speed/direction, hover height, scale and flat mode. */
public class FlatItems extends Module {
	public final BoolSetting bobbing = add(new BoolSetting("Bobbing", false));
	public final NumberSetting bobHeight = add(new NumberSetting("Bob Height", 100, 10, 250, 10, "%")
			.visibleWhen(bobbing::isEnabled));
	public final NumberSetting hoverOffset = add(new NumberSetting("Hover Offset", 0.0, -0.25, 0.5, 0.02));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.5, 0.0, 4.0, 0.1, "x"));
	public final BoolSetting reverseSpin = add(new BoolSetting("Reverse Spin", false)
			.visibleWhen(() -> spinSpeed.get() > 0.0));
	public final BoolSetting syncSpin = add(new BoolSetting("Sync All Spins", false));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05, "x"));
	public final BoolSetting layFlat = add(new BoolSetting("Lay Flat", false));
	public final NumberSetting flatTilt = add(new NumberSetting("Flat Tilt", 90, 0, 90, 5, "°")
			.visibleWhen(layFlat::isEnabled));
	public final BoolSetting staticWhenFlat = add(new BoolSetting("Static When Flat", false)
			.visibleWhen(layFlat::isEnabled));
	public final NumberSetting flatGroundOffset = add(new NumberSetting("Flat Offset Y", 0.0, -0.15, 0.25, 0.01)
			.visibleWhen(layFlat::isEnabled));

	public FlatItems() {
		super("Item Spin", "Customize dropped item bobbing, spin speed and scale", Category.VISUALS);
	}

	public boolean shouldBob() {
		return bobbing.isEnabled();
	}

	public float bobHeightScale() {
		return bobbing.isEnabled() ? bobHeight.floatValue() / 100.0f : 0.0f;
	}

	public float verticalOffset() {
		return hoverOffset.floatValue() + (layFlat.isEnabled() ? flatGroundOffset.floatValue() : 0.0f);
	}

	public float itemScale() {
		return scale.floatValue();
	}

	public boolean isLayFlat() {
		return layFlat.isEnabled();
	}

	public float flatTiltDegrees() {
		return flatTilt.floatValue();
	}

	/** Computes dropped item Y-axis spin angle in radians matching vanilla {@code ItemEntity.getSpin} scaled by speed. */
	public float computeSpin(float ageInTicks, float bobOffset) {
		float offset = syncSpin.isEnabled() ? 0.0f : bobOffset;
		if (layFlat.isEnabled() && staticWhenFlat.isEnabled()) {
			return offset;
		}
		float spd = spinSpeed.floatValue();
		if (spd <= 0.0f) {
			return offset;
		}
		float dir = reverseSpin.isEnabled() ? -1.0f : 1.0f;
		return (ageInTicks * spd * dir) / 20.0f + offset;
	}

	public static float computeSpin(float ageInTicks, float bobOffset, float speedMultiplier) {
		if (speedMultiplier <= 0.0f) {
			return bobOffset;
		}
		return (ageInTicks * speedMultiplier) / 20.0f + bobOffset;
	}
}
