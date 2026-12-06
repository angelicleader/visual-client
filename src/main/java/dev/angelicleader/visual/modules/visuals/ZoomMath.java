package dev.angelicleader.visual.modules.visuals;

/** Pure maths of the zoom module (unit-tested). */
public final class ZoomMath {
	public static final double SCROLL_STEP = 1.15;

	private ZoomMath() {
	}

	/** Frame-rate independent exponential approach of {@code current} towards {@code target}. */
	public static double approach(double current, double target, double dtSeconds, double speed) {
		if (speed <= 0 || dtSeconds <= 0 && current == target) {
			return target;
		}
		double a = 1 - Math.exp(-speed * Math.max(0, dtSeconds));
		double v = current + (target - current) * a;
		return Math.abs(v - target) < 1e-3 ? target : v;
	}

	/** Zoom factor after {@code wheel} scroll notches (positive = zoom in), clamped to [min, max]. */
	public static double scroll(double factor, double wheel, double min, double max) {
		double v = factor * Math.pow(SCROLL_STEP, wheel);
		return Math.max(min, Math.min(max, v));
	}
}
