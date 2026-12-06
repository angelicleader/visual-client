package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class FpsHud extends HudModule {
	public FpsHud() {
		super("FPS", "Frames per second", 16 / 1920f, 960 / 1080f);
		setDescriptionRu("Кадры в секунду");
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		String fps = Integer.toString(Minecraft.getInstance().getFps());
		float size = 13;
		float lw = Fonts.width("FPS", size, true);
		// width reserved for 3 digits so it does not jitter every frame
		width = 12 + lw + 8 + Math.max(Fonts.width("000", size, false), Fonts.width(fps, size, false)) + 12;
		height = 30;
		Render2D.shadow(g, 0, 4, width, height, 8, 14, Theme.SHADOW);
		Render2D.rect(g, 0, 0, width, height, 8, Theme.hudPanel());
		Render2D.outline(g, 0, 0, width, height, 8, 1, Theme.BORDER_HUD);
		Fonts.draw(g, "FPS", 12, 9, size, Theme.accent2(), true);
		Fonts.draw(g, fps, 12 + lw + 8, 9, size, Theme.TEXT, false);
	}
}
