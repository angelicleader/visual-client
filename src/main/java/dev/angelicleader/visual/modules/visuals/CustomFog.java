package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.renderer.fog.FogData;

/** Changes the open-air fog: distance, colour or no fog at all. Water/lava fog is left to No Fluid. */
public class CustomFog extends Module {
	private static final float FAR = 1.0E6F;
	public final ModeSetting mode = add(new ModeSetting("Mode", "Distance", "Distance", "Off"));
	public final NumberSetting start = add(new NumberSetting("Start", 16, 0, 512, 4).visibleWhen(() -> mode.is("Distance")));
	public final NumberSetting end = add(new NumberSetting("End", 96, 8, 1024, 8).visibleWhen(() -> mode.is("Distance")));
	public final BoolSetting hideEdge = add(new BoolSetting("Hide Chunk Edge", false));
	public final BoolSetting customColor = add(new BoolSetting("Custom Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(customColor::isEnabled));

	public CustomFog() {
		super("Custom Fog", "Fog distance and colour, or no fog", Category.VISUALS);
		setDescriptionRu("Дальность и цвет тумана или без тумана");
		setNameRu("Свой туман");
	}

	public void apply(FogData fog) {
		if (mode.is("Off")) {
			fog.environmentalStart = FAR;
			fog.environmentalEnd = FAR;
		} else {
			float s = start.floatValue();
			fog.environmentalStart = s;
			fog.environmentalEnd = Math.max(s + 1, end.floatValue());
		}
		if (hideEdge.isEnabled()) {
			fog.renderDistanceStart = FAR;
			fog.renderDistanceEnd = FAR;
		}
		if (customColor.isEnabled()) {
			int c = color.argb();
			fog.color.set((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, fog.color.w);
		}
	}
}
