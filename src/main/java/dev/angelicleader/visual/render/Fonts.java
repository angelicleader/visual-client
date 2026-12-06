package dev.angelicleader.visual.render;

import dev.angelicleader.visual.VisualClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import org.joml.Matrix3x2f;

/**
 * Client text: Inter (OFL, TTF via vanilla font definitions, Cyrillic included), never the vanilla bitmap font.
 * The glyph atlas is picked per draw so it is rasterised at about the on-screen pixel size ({@link FontVariants}),
 * sampled with linear filtering ({@code FontTextureMixin}), and the text origin is snapped to whole physical pixels.
 * Sizes are em heights in GUI units; positions may be fractional.
 */
public final class Fonts {
	/** Em height of every TTF definition, in GUI units. */
	public static final float BASE_SIZE = 9f;
	private static final FontDescription[][] VARIANTS = new FontDescription[2][FontVariants.LEVELS.length];

	static {
		for (int i = 0; i < FontVariants.LEVELS.length; i++) {
			VARIANTS[0][i] = new FontDescription.Resource(VisualClient.id(FontVariants.path(FontVariants.LEVELS[i], false)));
			VARIANTS[1][i] = new FontDescription.Resource(VisualClient.id(FontVariants.path(FontVariants.LEVELS[i], true)));
		}
	}

	private Fonts() {
	}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	private static int guiScale() {
		return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
	}

	private static FontDescription variant(float pixelsPerEm, boolean bold) {
		int level = FontVariants.level(pixelsPerEm);
		for (int i = 0; i < FontVariants.LEVELS.length; i++) {
			if (FontVariants.LEVELS[i] == level) {
				return VARIANTS[bold ? 1 : 0][i];
			}
		}
		return VARIANTS[bold ? 1 : 0][0];
	}

	private static Component text(String s, FontDescription font) {
		return Component.literal(s).withStyle(Style.EMPTY.withFont(font));
	}

	/** Component in the client font sized for text of {@code size} GUI units at the current GUI scale. */
	public static Component text(String s, float size, boolean bold) {
		return text(s, variant(size * guiScale(), bold));
	}

	public static float width(String s, float size, boolean bold) {
		return font().width(text(s, size, bold)) * (size / BASE_SIZE);
	}

	public static float height(float size) {
		return size;
	}

	public static void draw(GuiGraphicsExtractor g, String s, float x, float y, float size, int color, boolean bold) {
		if (s == null || s.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		int gs = guiScale();
		float scale = size / BASE_SIZE;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		Matrix3x2f m = g.pose();
		float poseScale = (float) Math.sqrt(Math.abs(m.m00 * m.m11 - m.m01 * m.m10));
		if (poseScale > 1e-4f && Math.abs(m.m01) < 1e-4f && Math.abs(m.m10) < 1e-4f) {
			// snap the baseline origin to the physical pixel grid so stems land on whole pixels
			float sx = Math.round(m.m20 * gs) / (float) gs - m.m20;
			float sy = Math.round(m.m21 * gs) / (float) gs - m.m21;
			g.pose().translate(sx / m.m00, sy / m.m11);
		}
		g.pose().scale(scale, scale);
		g.text(font(), text(s, variant(size * gs * Math.max(poseScale, 1e-4f), bold)), 0, 0, color, false);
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
		String ell = "\u2026";
		for (int i = s.length() - 1; i > 0; i--) {
			String t = s.substring(0, i) + ell;
			if (width(t, size, bold) <= maxWidth) {
				return t;
			}
		}
		return ell;
	}
}
