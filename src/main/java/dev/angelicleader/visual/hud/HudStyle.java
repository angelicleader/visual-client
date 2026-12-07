package dev.angelicleader.visual.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.render.LiquidGlass;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The shared look of HUD cards (reference frames 07:00, 07:45 and the official 1080p screenshot). */
public final class HudStyle {
	private HudStyle() {
	}

	/** Card: Liquid Glass when enabled, otherwise soft shadow, backdrop blur and dark tint. {@code a} fades the whole card. */
	public static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float a) {
		if (Theme.liquidGlassHud()) {
			LiquidGlass.hudCard(g, x, y, w, h, radius, a);
			return;
		}
		Render2D.shadow(g, x, y + 3, w, h, radius, 12, ColorUtil.multiplyAlpha(Theme.SHADOW, a));
		boolean blurred = Theme.hudBlur() && Render2D.blur(g, x, y, w, h, radius, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
		Render2D.rect(g, x, y, w, h, radius, ColorUtil.multiplyAlpha(blurred ? Theme.HUD : Theme.HUD_SOLID, a));
	}

	public static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius) {
		card(g, x, y, w, h, radius, 1f);
	}
}
