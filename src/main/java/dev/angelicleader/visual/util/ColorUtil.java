package dev.angelicleader.visual.util;

public final class ColorUtil {
	private ColorUtil() {
	}

	public static int argb(int a, int r, int g, int b) {
		return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	public static int alpha(int c) {
		return c >>> 24;
	}

	public static int red(int c) {
		return c >> 16 & 0xFF;
	}

	public static int green(int c) {
		return c >> 8 & 0xFF;
	}

	public static int blue(int c) {
		return c & 0xFF;
	}

	public static int withAlpha(int c, int a) {
		return (clamp(a) << 24) | (c & 0xFFFFFF);
	}

	/** Multiplies the colour's alpha by f (0..1). */
	public static int multiplyAlpha(int c, float f) {
		return withAlpha(c, Math.round(alpha(c) * Math.max(0, Math.min(1, f))));
	}

	public static int lerp(int c1, int c2, float t) {
		float k = Math.max(0, Math.min(1, t));
		return argb(
				Math.round(alpha(c1) + (alpha(c2) - alpha(c1)) * k),
				Math.round(red(c1) + (red(c2) - red(c1)) * k),
				Math.round(green(c1) + (green(c2) - green(c1)) * k),
				Math.round(blue(c1) + (blue(c2) - blue(c1)) * k));
	}

	/** Health bar colour: red when low, accent-ish green when full. */
	public static int healthColor(float fraction) {
		float f = Math.max(0, Math.min(1, fraction));
		return f < 0.5f ? lerp(0xFFFF4D5E, 0xFFFFC14D, f * 2) : lerp(0xFFFFC14D, 0xFF4DE08A, (f - 0.5f) * 2);
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}
}
