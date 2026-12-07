package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Custom third-person camera distance, shoulder/height offsets, smooth transitions, and optional wall-clipping bypass. */
public class CameraTweaks extends Module {
	public final NumberSetting distance = add(new NumberSetting("Distance", 4.0, 2.0, 10.0, 0.25));
	public final BoolSetting separateFront = add(new BoolSetting("Separate Front Distance", false));
	public final NumberSetting frontDistance = add(new NumberSetting("Front Distance", 4.0, 2.0, 10.0, 0.25)
			.visibleWhen(separateFront::isEnabled));
	public final NumberSetting ridingMultiplier = add(new NumberSetting("Riding Multiplier", 1.0, 0.5, 2.0, 0.1, "x"));
	public final NumberSetting offsetX = add(new NumberSetting("Shoulder Offset X", 0.0, -2.0, 2.0, 0.05));
	public final NumberSetting offsetY = add(new NumberSetting("Height Offset Y", 0.0, -1.5, 1.5, 0.05));
	public final BoolSetting smoothTransition = add(new BoolSetting("Smooth Distance", false));
	public final NumberSetting smoothSpeed = add(new NumberSetting("Transition Speed", 10.0, 2.0, 25.0, 1.0)
			.visibleWhen(smoothTransition::isEnabled));
	public final BoolSetting noClip = add(new BoolSetting("No Camera Clip", false));
	public final BoolSetting sneakNoClip = add(new BoolSetting("No Clip While Sneaking", false)
			.visibleWhen(() -> !noClip.isEnabled()));

	private float animatedDistance = -1f;
	private long lastNanos;

	public CameraTweaks() {
		super("Camera Tweaks", "Custom third-person camera distance and no wall clip", Category.VISUALS);
	}

	/** Target third-person camera distance in blocks. */
	public float desiredDistance() {
		return distance.floatValue();
	}

	/** Target third-person camera distance accounting for perspective (front/back) and riding state. */
	public float desiredDistance(boolean frontView, boolean riding) {
		float base = frontView && separateFront.isEnabled() ? frontDistance.floatValue() : distance.floatValue();
		float mult = riding ? ridingMultiplier.floatValue() : 1.0f;
		return Math.max(1.5f, Math.min(18.0f, base * mult));
	}

	/** True when wall pushback clipping in third person should be skipped. */
	public boolean isNoClip() {
		return noClip.isEnabled();
	}

	/** True when wall pushback clipping should be skipped for the current sneaking state. */
	public boolean isNoClip(boolean sneaking) {
		return noClip.isEnabled() || (sneaking && sneakNoClip.isEnabled());
	}

	/** Smooths distance transitions when enabled. */
	public float smoothDistance(float targetDistance) {
		if (!smoothTransition.isEnabled()) {
			animatedDistance = targetDistance;
			lastNanos = 0L;
			return targetDistance;
		}
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;
		animatedDistance = stepDistance(animatedDistance < 0f ? targetDistance : animatedDistance, targetDistance, dt, smoothSpeed.get());
		return animatedDistance;
	}

	/** Pure frame-rate independent exponential smoothing step for camera distance. */
	public static float stepDistance(float current, float target, double dtSeconds, double speed) {
		if (speed <= 0.0 || dtSeconds <= 0.0) {
			return target;
		}
		float alpha = (float) (1.0 - Math.exp(-speed * Math.min(0.25, dtSeconds)));
		float next = current + (target - current) * alpha;
		return Math.abs(next - target) < 1e-3f ? target : next;
	}

	/** Pure helper resolving the effective third-person distance given vanilla distance. */
	public static float resolveDistance(float configuredDistance, boolean enabled, float vanillaDistance) {
		if (!enabled) {
			return vanillaDistance;
		}
		return Math.max(2.0f, Math.min(10.0f, configuredDistance));
	}

	@Override
	protected void onDisable() {
		animatedDistance = -1f;
		lastNanos = 0L;
	}
}
