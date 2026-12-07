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
import net.minecraft.client.renderer.fog.FogData;

/** Changes the open-air fog: distance, colour or no fog at all. Water/lava fog is left to No Fluid. */
public class CustomFog extends Module {
	private static final float FAR = 1.0E6F;
	public final ModeSetting mode = add(new ModeSetting("Mode", "Distance", "Distance", "Off"));
	public final NumberSetting start = add(new NumberSetting("Start", 16, 0, 512, 4).visibleWhen(() -> mode.is("Distance")));
	public final NumberSetting end = add(new NumberSetting("End", 96, 8, 1024, 8).visibleWhen(() -> mode.is("Distance")));
	public final NumberSetting skyEndScale = add(new NumberSetting("Sky Fog Scale", 100, 10, 300, 10, "%")
			.visibleWhen(() -> mode.is("Distance")));
	public final NumberSetting cloudEndScale = add(new NumberSetting("Cloud Fog Scale", 100, 10, 300, 10, "%")
			.visibleWhen(() -> mode.is("Distance")));
	public final NumberSetting fogDensity = add(new NumberSetting("Fog Density", 100, 0, 100, 5, "%")
			.visibleWhen(() -> !mode.is("Off")));
	public final BoolSetting hideEdge = add(new BoolSetting("Hide Chunk Edge", false));
	public final BoolSetting customColor = add(new BoolSetting("Custom Color", true));
	public final ModeSetting colorMode = add(new ModeSetting("Color Mode", "Static", "Static", "Accent", "Rainbow", "Gradient")
			.visibleWhen(customColor::isEnabled));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF)
			.visibleWhen(() -> customColor.isEnabled() && (colorMode.is("Static") || colorMode.is("Gradient"))));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5CE1E6)
			.visibleWhen(() -> customColor.isEnabled() && colorMode.is("Gradient")));
	public final NumberSetting colorSpeed = add(new NumberSetting("Color Speed", 1.0, 0.2, 5.0, 0.1, "x")
			.visibleWhen(() -> customColor.isEnabled() && (colorMode.is("Rainbow") || colorMode.is("Gradient"))));
	public final NumberSetting colorBlend = add(new NumberSetting("Color Blend", 100, 10, 100, 5, "%")
			.visibleWhen(customColor::isEnabled));
	public final BoolSetting affectOverworld = add(new BoolSetting("Overworld", true));
	public final BoolSetting affectNether = add(new BoolSetting("Nether", true));
	public final BoolSetting affectEnd = add(new BoolSetting("The End", true));

	public CustomFog() {
		super("Custom Fog", "Fog distance and colour, or no fog", Category.VISUALS);
	}

	/** Checks whether Custom Fog applies in the given dimension identifier path. */
	public boolean affectsDimension(String dimId) {
		if (dimId == null || dimId.isBlank()) {
			return true;
		}
		String lower = dimId.toLowerCase(java.util.Locale.ROOT);
		if (lower.contains("nether")) {
			return affectNether.isEnabled();
		}
		if (lower.contains("the_end") || lower.endsWith(":end") || lower.equals("end")) {
			return affectEnd.isEnabled();
		}
		return affectOverworld.isEnabled();
	}

	/** Computes target ARGB colour for the active colour mode at the given timestamp. */
	public int resolveColor(long nowMs, int accentArgb) {
		return switch (colorMode.get()) {
			case "Accent" -> accentArgb;
			case "Rainbow" -> {
				float hue = (float) ((nowMs * 0.0001 * colorSpeed.get()) % 1.0);
				yield SkyColor.hsbToRgb(hue, 0.72f, 0.95f);
			}
			case "Gradient" -> {
				float wave = (float) (0.5 - 0.5 * Math.cos(nowMs * 0.0012 * colorSpeed.get()));
				yield ColorUtil.lerp(color.argb(), secondColor.argb(), wave);
			}
			default -> color.argb();
		};
	}

	public void apply(FogData fog) {
		if (mode.is("Off")) {
			fog.environmentalStart = FAR;
			fog.environmentalEnd = FAR;
		} else {
			float s = start.floatValue();
			fog.environmentalStart = s;
			fog.environmentalEnd = Math.max(s + 1, end.floatValue());
			fog.skyEnd *= skyEndScale.floatValue() / 100f;
			fog.cloudEnd *= cloudEndScale.floatValue() / 100f;
			fog.color.w *= fogDensity.floatValue() / 100f;
		}
		if (hideEdge.isEnabled()) {
			fog.renderDistanceStart = FAR;
			fog.renderDistanceEnd = FAR;
		}
		if (customColor.isEnabled()) {
			int accent = VisualClient.get() != null ? Theme.accent() : color.argb();
			int c = resolveColor(System.currentTimeMillis(), accent);
			float tr = (c >> 16 & 255) / 255f;
			float tg = (c >> 8 & 255) / 255f;
			float tb = (c & 255) / 255f;
			float blend = colorBlend.floatValue() / 100f;
			float r = fog.color.x + (tr - fog.color.x) * blend;
			float g = fog.color.y + (tg - fog.color.y) * blend;
			float b = fog.color.z + (tb - fog.color.z) * blend;
			fog.color.set(r, g, b, fog.color.w);
		}
	}
}
