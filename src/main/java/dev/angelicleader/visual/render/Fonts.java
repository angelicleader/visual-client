package dev.angelicleader.visual.render;

import dev.angelicleader.visual.VisualClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

/**
 * Text in the client font (Inter, TTF via a vanilla font definition, Cyrillic included).
 * Sizes are drawn by scaling the pose, so text can be positioned on fractional coordinates.
 */
public final class Fonts {
	public static final FontDescription REGULAR = new FontDescription.Resource(VisualClient.id("inter"));
	public static final FontDescription BOLD = new FontDescription.Resource(VisualClient.id("inter_bold"));
	/** Native glyph height of the TTF definitions, in GUI units. */
	public static final float BASE_SIZE = 9f;

	private Fonts() {
	}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	public static Component text(String s, boolean bold) {
		return Component.literal(s).withStyle(Style.EMPTY.withFont(bold ? BOLD : REGULAR));
	}

	public static float width(String s, float size, boolean bold) {
		return font().width(text(s, bold)) * (size / BASE_SIZE);
	}

	public static float height(float size) {
		return size;
	}

	public static void draw(GuiGraphicsExtractor g, String s, float x, float y, float size, int color, boolean bold) {
		if (s == null || s.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		float scale = size / BASE_SIZE;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font(), text(s, bold), 0, 0, color, false);
		g.pose().popMatrix();
	}

	public static void drawCentered(GuiGraphicsExtractor g, String s, float cx, float y, float size, int color, boolean bold) {
		draw(g, s, cx - width(s, size, bold) / 2f, y, size, color, bold);
	}

	public static void drawRight(GuiGraphicsExtractor g, String s, float rightX, float y, float size, int color, boolean bold) {
		draw(g, s, rightX - width(s, size, bold), y, size, color, bold);
	}

	/** Cuts the string with an ellipsis so it fits maxWidth. */
	public static String trim(String s, float size, boolean bold, float maxWidth) {
		if (width(s, size, bold) <= maxWidth) {
			return s;
		}
		String ell = "…";
		for (int i = s.length() - 1; i > 0; i--) {
			String t = s.substring(0, i) + ell;
			if (width(t, size, bold) <= maxWidth) {
				return t;
			}
		}
		return ell;
	}
}
