package dev.angelicleader.visual.render;

import dev.angelicleader.visual.util.ColorUtil;

/**
 * Pure-Java math and parameter-packing helpers for {@link LiquidGlass} and the {@code liquid_glass} shader.
 * <p>
 * Mirrors the shader's SDF, analytic normal, rim refraction, adaptive frosted opacity, and directional Fresnel
 * formulas so they can be verified deterministically in headless unit tests.
 */
public final class LiquidGlassMath {
	public static final int MAX_BEVEL_PACKED = 32767;
	public static final int MAX_SPECULAR_PACKED = 255;

	public static final float REFRACT_UV_STRENGTH = 0.012f;
	public static final float DISPERSION_UV_STRENGTH = 0.0013f;
	public static final float UV_MIN = 0.002f;
	public static final float UV_MAX = 0.998f;

	private static final float LIGHT_X;
	private static final float LIGHT_Y;

	static {
		float len = (float) Math.hypot(-0.55, -0.83);
		LIGHT_X = -0.55f / len;
		LIGHT_Y = -0.83f / len;
	}

	private LiquidGlassMath() {
	}

	public static float clamp(float v, float min, float max) {
		if (Float.isNaN(v)) {
			return min;
		}
		return Math.max(min, Math.min(max, v));
	}

	public static float clamp01(float v) {
		return clamp(v, 0f, 1f);
	}

	public static float smoothstep(float edge0, float edge1, float x) {
		if (edge1 <= edge0) {
			return x >= edge1 ? 1f : 0f;
		}
		float t = clamp01((x - edge0) / (edge1 - edge0));
		return t * t * (3f - 2f * t);
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	/** Clamps corner radius to {@code [0, min(halfW, halfH)]}. */
	public static float clampRadius(float radius, float halfW, float halfH) {
		return clamp(radius, 0f, Math.max(0f, Math.min(halfW, halfH)));
	}

	/** Clamps bevel width to {@code [0, min(halfW, halfH)]}. */
	public static float clampBevel(float bevel, float halfW, float halfH) {
		return clamp(bevel, 0f, Math.max(0f, Math.min(halfW, halfH)));
	}

	/** Packs bevel width (GUI units) for {@code UV1.x} ({@code bevel * 16}, clamped to {@code 0..32767}). */
	public static int packBevel(float bevel) {
		if (Float.isNaN(bevel) || bevel <= 0f) {
			return 0;
		}
		return Math.min(MAX_BEVEL_PACKED, Math.round(bevel * 16f));
	}

	public static float unpackBevel(int packed) {
		return Math.max(0, packed) / 16f;
	}

	/** Packs highlight/glass strength ({@code 0..1}) for {@code UV1.y} ({@code strength * 256}, clamped to {@code 0..255}). */
	public static int packSpecular(float strength) {
		return Math.min(MAX_SPECULAR_PACKED, Math.max(0, Math.round(clamp01(strength) * 256f)));
	}

	public static float unpackSpecular(int packed) {
		return Math.min(MAX_SPECULAR_PACKED, Math.max(0, packed & 255)) / 256f;
	}

	/**
	 * Packs specular strength ({@code 0..1}, low byte) and user glass opacity ({@code 0..1}, high bits 8..14 as
	 * {@code round(opacity * 100) + 1}, where 0 means legacy adaptive default) into {@code UV1.y}.
	 */
	public static int packSpecularAndOpacity(float strength, float userOpacity) {
		int spec = packSpecular(strength);
		int opCode = Math.round(clamp01(userOpacity) * 100f) + 1;
		return (opCode << 8) | spec;
	}

	/** Unpacks user opacity encoded in {@code UV1.y}, or {@code -1f} when using legacy default mode. */
	public static float unpackOpacity(int packed) {
		int code = (packed >> 8) & 127;
		return code > 0 ? (code - 1) / 100f : -1f;
	}

	/** Maps {@code Glass Blur} strength ({@code 0..1}) to Kawase pyramid depth ({@code 0 = sharp copy, 1..4 = deeper blur}). */
	public static int blurLevels(float blurStrength) {
		float b = clamp01(blurStrength);
		if (b <= 0.01f) {
			return 0;
		}
		if (b <= 0.25f) {
			return 1;
		}
		if (b <= 0.50f) {
			return 2;
		}
		if (b <= 0.75f) {
			return 3;
		}
		return 4;
	}

	/** Packs the vertex colour attribute: tint RGB paired with the overall fade alpha {@code [0..1]}. */
	public static int packGlassVertexColor(int tintColor, float alpha) {
		return ColorUtil.withAlpha(tintColor, Math.round(clamp01(alpha) * 255f));
	}

	/**
	 * Resolves a pill tint ARGB colour into an opaque RGB tint:
	 * <ul>
	 *     <li>{@code 0} (fully empty) falls back to {@code neutralBaseRgb}</li>
	 *     <li>opaque ({@code alpha == 255}) or bare RGB ({@code alpha == 0}, non-zero RGB) keeps its RGB verbatim</li>
	 *     <li>partial alpha ({@code 1..254}) blends the tint smoothly onto {@code neutralBaseRgb}</li>
	 * </ul>
	 */
	public static int resolveTintRgb(int tintColor, int neutralBaseRgb) {
		if (tintColor == 0) {
			return neutralBaseRgb & 0xFFFFFF;
		}
		int a = ColorUtil.alpha(tintColor);
		if (a == 0 || a == 255) {
			return tintColor & 0xFFFFFF;
		}
		return ColorUtil.lerp(0xFF000000 | (neutralBaseRgb & 0xFFFFFF), 0xFF000000 | (tintColor & 0xFFFFFF), a / 255f) & 0xFFFFFF;
	}

	/** Exact signed distance to a rounded rectangle centered at the origin with half-size {@code (bx, by)} and radius {@code r}. */
	public static float roundedBoxSdf(float px, float py, float bx, float by, float r) {
		float qx = Math.abs(px) - bx + r;
		float qy = Math.abs(py) - by + r;
		float ox = Math.max(qx, 0f);
		float oy = Math.max(qy, 0f);
		return Math.min(Math.max(qx, qy), 0f) + (float) Math.hypot(ox, oy) - r;
	}

	/**
	 * Analytic outward unit normal of {@link #roundedBoxSdf}, matching {@code liquid_glass.fsh}.
	 * Exact on all straight edges and circular corner arcs; blends continuously across interior diagonals.
	 */
	public static float[] roundedBoxNormal(float px, float py, float bx, float by, float r) {
		float sx = px < 0f ? -1f : 1f;
		float sy = py < 0f ? -1f : 1f;
		float qx = Math.abs(px) - bx + r;
		float qy = Math.abs(py) - by + r;
		float posX = Math.max(qx, 0f);
		float posY = Math.max(qy, 0f);
		float lenQ = (float) Math.hypot(posX, posY);
		if (lenQ > 1e-5f) {
			return new float[]{sx * (posX / lenQ), sy * (posY / lenQ)};
		}
		float depth = Math.max(-Math.max(qx, qy), 1e-4f);
		float t = smoothstep(-depth, depth, qx - qy);
		float bxN = t;
		float byN = 1f - t;
		float invLen = 1f / (float) Math.hypot(bxN, byN);
		return new float[]{sx * bxN * invLen, sy * byN * invLen};
	}

	/**
	 * Computes the refracted texture UV for a bevel fragment, matching {@code liquid_glass.fsh}:
	 * flips GUI {@code +y} (down) into texture {@code +v} (up), scales isotropically by texture aspect,
	 * bends gently inward along {@code -uvNormal}, and clamps safely to {@code [0.002, 0.998]}.
	 */
	public static float[] refractionUv(float uvX, float uvY, float nx, float ny, float edge, float texW, float texH) {
		float safeW = Math.max(texW, 1f);
		float safeH = Math.max(texH, 1f);
		float minDim = Math.min(safeW, safeH);
		float aspectX = minDim / safeW;
		float aspectY = minDim / safeH;
		float rimCurve = clamp01(edge) * clamp01(edge);
		float uvNx = nx * aspectX;
		float uvNy = -ny * aspectY;
		float rx = clamp(uvX - uvNx * (rimCurve * REFRACT_UV_STRENGTH), UV_MIN, UV_MAX);
		float ry = clamp(uvY - uvNy * (rimCurve * REFRACT_UV_STRENGTH), UV_MIN, UV_MAX);
		return new float[]{rx, ry};
	}

	/** Adaptive frosted tint opacity matching {@code liquid_glass.fsh} (0.28..0.36 normally, up to 0.52 over bright sky). */
	public static float adaptiveTintOpacity(float sceneLuma, float tintLuma) {
		return resolveTintOpacity(sceneLuma, tintLuma, -1f);
	}

	/** Tint opacity with optional user override ({@code 0..1}); {@code < 0} uses legacy adaptive default. */
	public static float resolveTintOpacity(float sceneLuma, float tintLuma, float userOpacity) {
		float luma = clamp01(sceneLuma);
		float tLuma = clamp01(tintLuma);
		float baseTint = lerp(0.28f, 0.36f, smoothstep(0.20f, 0.65f, luma));
		float brightBoost = smoothstep(0.65f, 0.95f, luma);
		float adaptiveRange = lerp(0.16f, 0.04f, smoothstep(0.30f, 0.75f, tLuma));
		if (userOpacity >= 0f) {
			float skyLift = brightBoost * adaptiveRange * smoothstep(0f, 0.25f, userOpacity);
			return clamp(userOpacity + skyLift, 0f, 0.95f);
		}
		return baseTint + brightBoost * adaptiveRange;
	}

	/** Directional Fresnel rim intensity for outward normal {@code (nx, ny)} and glass strength {@code [0..1]}. */
	public static float rimIntensity(float nx, float ny, float strength) {
		float s = clamp01(strength);
		float nDotL = nx * LIGHT_X + ny * LIGHT_Y;
		float keyPos = Math.max(nDotL, 0f);
		float bouncePos = Math.max(-nDotL, 0f);
		float keyLight = keyPos * (float) Math.sqrt(keyPos);
		float bounceLight = bouncePos * bouncePos;
		return (0.14f + keyLight * 0.62f + bounceLight * 0.32f) * s;
	}
}
