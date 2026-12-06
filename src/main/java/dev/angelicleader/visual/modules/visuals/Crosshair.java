package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Replaces the vanilla crosshair with a rounded, configurable one. */
public class Crosshair extends Module {
	private final NumberSetting length = add(new NumberSetting("Length", 4, 1, 10, 0.5));
	private final NumberSetting gap = add(new NumberSetting("Gap", 2.5, 0, 8, 0.5));
	private final NumberSetting thickness = add(new NumberSetting("Thickness", 1.5, 0.5, 4, 0.5));
	private final BoolSetting dot = add(new BoolSetting("Dot", true));
	private final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFFFF).visibleWhen(() -> !useAccent.isEnabled()));

	public Crosshair() {
		super("Crosshair", "Rounded custom crosshair", Category.VISUALS);
		setDescriptionRu("Скруглённый настраиваемый прицел");
		setNameRu("Прицел");
	}

	public void draw(GuiGraphicsExtractor g) {
		float cx = g.guiWidth() / 2f;
		float cy = g.guiHeight() / 2f;
		float l = length.floatValue();
		float gp = gap.floatValue();
		float t = thickness.floatValue();
		int c = useAccent.isEnabled() ? Theme.accent() : color.argb();
		int outline = ColorUtil.withAlpha(0x000000, (int) (ColorUtil.alpha(c) * 0.5));
		float r = t / 2f;
		float[][] bars = {
				{cx - t / 2f, cy - gp - l, t, l}, {cx - t / 2f, cy + gp, t, l},
				{cx - gp - l, cy - t / 2f, l, t}, {cx + gp, cy - t / 2f, l, t}
		};
		for (float[] b : bars) {
			Render2D.rect(g, b[0] - 0.5f, b[1] - 0.5f, b[2] + 1, b[3] + 1, r + 0.5f, outline);
			Render2D.rect(g, b[0], b[1], b[2], b[3], r, c);
		}
		if (dot.isEnabled()) {
			Render2D.circle(g, cx, cy, t / 2f + 0.5f, outline);
			Render2D.circle(g, cx, cy, t / 2f, c);
		}
	}
}
