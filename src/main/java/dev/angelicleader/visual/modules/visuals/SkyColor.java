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
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/** Custom client-side sky tint, solid override, gradient, accent match or smooth rainbow sky. */
public class SkyColor extends Module {
	private static final int FALLBACK_ACCENT = 0xFF8E7DFF;

	public final ModeSetting mode = add(new ModeSetting("Mode", "Custom", "Custom", "Tint", "Rainbow", "Gradient", "Accent"));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFF7B5CFF)
			.visibleWhen(() -> mode.is("Custom") || mode.is("Tint") || mode.is("Gradient")));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF38D9F5)
			.visibleWhen(() -> mode.is("Gradient")));
	public final NumberSetting gradientSpeed = add(new NumberSetting("Gradient Speed", 0.8, 0.1, 4.0, 0.1, "x")
			.visibleWhen(() -> mode.is("Gradient")));
	public final NumberSetting tintStrength = add(new NumberSetting("Tint Strength", 60, 10, 100, 5, "%")
			.visibleWhen(() -> mode.is("Tint")));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 5.0, 0.1, "x")
			.visibleWhen(() -> mode.is("Rainbow")));
	public final NumberSetting saturation = add(new NumberSetting("Saturation", 75, 10, 100, 5, "%")
			.visibleWhen(() -> mode.is("Rainbow")));
	public final NumberSetting brightness = add(new NumberSetting("Brightness", 95, 20, 100, 5, "%")
			.visibleWhen(() -> mode.is("Rainbow")));
	public final BoolSetting customNightSky = add(new BoolSetting("Custom Night Sky", false)
			.visibleWhen(() -> mode.is("Custom") || mode.is("Tint")));
	public final ColorSetting nightColor = add(new ColorSetting("Night Sky Color", 0xFF141838)
			.visibleWhen(() -> (mode.is("Custom") || mode.is("Tint")) && customNightSky.isEnabled()));
	public final BoolSetting tintSunrise = add(new BoolSetting("Tint Sunrise", false));
	public final NumberSetting sunriseBlend = add(new NumberSetting("Sunrise Blend", 55, 10, 100, 5, "%")
			.visibleWhen(tintSunrise::isEnabled));
	public final NumberSetting starBrightness = add(new NumberSetting("Star Brightness", 100, 0, 200, 10, "%"));
	public final BoolSetting daytimeStars = add(new BoolSetting("Daytime Stars", false));
	public final BoolSetting hideVoidHorizon = add(new BoolSetting("Hide Void Horizon", false));
	public final BoolSetting hideEndFlash = add(new BoolSetting("Hide End Flash", false));

	public SkyColor() {
		super("Sky Color", "Custom sky tint, solid color or rainbow sky", Category.VISUALS);
	}

	/** Converts HSB (hue any float wrapping 0..1, saturation 0..1, brightness 0..1) into opaque ARGB. */
	public static int hsbToRgb(float hue, float saturation, float brightness) {
		float s = clamp01(saturation);
		float v = clamp01(brightness);
		float h = hue - (float) Math.floor(hue);
		float sector = h * 6.0f;
		int i = (int) Math.floor(sector);
		float f = sector - i;
		float p = v * (1.0f - s);
		float q = v * (1.0f - s * f);
		float t = v * (1.0f - s * (1.0f - f));
		float r, g, b;
		switch (i % 6) {
			case 0 -> {
				r = v;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = v;
				b = p;
			}
			case 2 -> {
				r = p;
				g = v;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = v;
			}
			case 4 -> {
				r = t;
				g = p;
				b = v;
			}
			default -> {
				r = v;
				g = p;
				b = q;
			}
		}
		int ri = Math.round(r * 255.0f) & 0xFF;
		int gi = Math.round(g * 255.0f) & 0xFF;
		int bi = Math.round(b * 255.0f) & 0xFF;
		return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
	}

	/** Computes normalized [r, g, b] in 0..1 for a cycling rainbow sky. */
	public static float[] rainbowRgb(long timeMs, float speed, float saturation, float brightness) {
		float cycleMs = 12000.0f / Math.max(0.05f, speed);
		float hue = (float) ((timeMs % (long) Math.max(1.0f, cycleMs)) / (double) cycleMs);
		if (hue < 0.0f) {
			hue += 1.0f;
		}
		return rgbFromArgb(hsbToRgb(hue, saturation, brightness));
	}

	/** Extracts normalized [r, g, b] components in 0..1 from an ARGB color. */
	public static float[] rgbFromArgb(int argb) {
		return new float[]{
				((argb >> 16) & 0xFF) / 255.0f,
				((argb >> 8) & 0xFF) / 255.0f,
				(argb & 0xFF) / 255.0f
		};
	}

	/** Linearly blends two normalized RGB triples. */
	public static float[] blendRgb(float br, float bg, float bb, float tr, float tg, float tb, float factor) {
		float k = clamp01(factor);
		return new float[]{
				br + (tr - br) * k,
				bg + (tg - bg) * k,
				bb + (tb - bb) * k
		};
	}

	/** Pure-Java computation of the final normalized [r, g, b] sky color. */
	public float[] computeRgb(float vanillaR, float vanillaG, float vanillaB, long timeMs) {
		return computeRgb(vanillaR, vanillaG, vanillaB, timeMs, 0.0f);
	}

	/** Pure-Java computation of the final normalized [r, g, b] sky color with optional night factor [0..1]. */
	public float[] computeRgb(float vanillaR, float vanillaG, float vanillaB, long timeMs, float nightFactor) {
		float nf = customNightSky.isEnabled() ? clamp01(nightFactor) : 0.0f;
		int dayOrNight = nf > 0.001f ? ColorUtil.lerp(color.argb(), nightColor.argb(), nf) : color.argb();
		return switch (mode.get()) {
			case "Rainbow" -> rainbowRgb(timeMs, rainbowSpeed.floatValue(),
					saturation.floatValue() / 100.0f, brightness.floatValue() / 100.0f);
			case "Gradient" -> {
				float wave = (float) (0.5 - 0.5 * Math.cos(timeMs * 0.0012 * gradientSpeed.get()));
				yield rgbFromArgb(ColorUtil.lerp(color.argb(), secondColor.argb(), wave));
			}
			case "Accent" -> rgbFromArgb(resolveAccent());
			case "Tint" -> {
				float[] target = rgbFromArgb(dayOrNight);
				yield blendRgb(vanillaR, vanillaG, vanillaB, target[0], target[1], target[2],
						tintStrength.floatValue() / 100.0f);
			}
			default -> rgbFromArgb(dayOrNight);
		};
	}

	/** Applies the configured sky color and star/horizon tweaks to the extracted MC 26.3 {@link SkyRenderState}. */
	public void apply(SkyRenderState state) {
		if (hideEndFlash.isEnabled()) {
			state.endFlashIntensity = 0.0f;
		}
		if (hideVoidHorizon.isEnabled()) {
			state.shouldRenderDarkDisc = false;
		}
		float nightFactor = clamp01(state.starBrightness * 2.0f);
		float starScale = starBrightness.floatValue() / 100.0f;
		state.starBrightness = Math.max(0.0f, Math.min(1.0f, state.starBrightness * starScale));
		if (daytimeStars.isEnabled()) {
			state.starBrightness = Math.max(state.starBrightness, Math.min(1.0f, 0.5f * starScale));
		}

		Vector3fc vanilla = state.skyColor;
		if (vanilla == null) {
			return;
		}
		float[] rgb = computeRgb(vanilla.x(), vanilla.y(), vanilla.z(), System.currentTimeMillis(), nightFactor);
		state.skyColor = new Vector3f(rgb[0], rgb[1], rgb[2]);
		if (tintSunrise.isEnabled() && state.sunriseAndSunsetColor != null) {
			Vector4fc sun = state.sunriseAndSunsetColor;
			float[] blended = blendRgb(sun.x(), sun.y(), sun.z(), rgb[0], rgb[1], rgb[2], sunriseBlend.floatValue() / 100.0f);
			state.sunriseAndSunsetColor = new Vector4f(blended[0], blended[1], blended[2], sun.w());
		}
	}

	private static int resolveAccent() {
		return VisualClient.get() != null ? Theme.accent() : FALLBACK_ACCENT;
	}

	private static float clamp01(float v) {
		return Math.max(0.0f, Math.min(1.0f, v));
	}
}
