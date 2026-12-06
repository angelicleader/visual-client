package dev.angelicleader.visual.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * The list card used by Potions / Keybinds / Cooldowns in the reference (official 1080p screenshot, trailer 07:00):
 * accent icon + bold title, then rows with an optional thin colour bar, a 13 px icon, a light name on the left and a
 * bold white value on the right. Sizes are 1080p pixels.
 */
public final class ListCard {
	public static final float HEADER = 40;
	public static final float ROW = 26;
	private static final float TITLE = 13;
	private static final float TEXT = 12;

	/** One row. {@code bar} 0 = no colour bar; {@code icon} may be null; {@code dim} greys the row out. */
	public record Row(int bar, BiConsumer<GuiGraphicsExtractor, float[]> icon, String name, String value, boolean dim) {
	}

	private ListCard() {
	}

	public static float width(String title, List<Row> rows, float min) {
		float w = Math.max(min, 34 + Fonts.width(title, TITLE, false) + 16);
		for (Row r : rows) {
			float left = (r.bar != 0 ? 8 : 0) + (r.icon != null ? 18 : 0) + 12;
			w = Math.max(w, left + Fonts.width(r.name, TEXT, false) + 18 + Fonts.width(r.value, TEXT, true) + 12);
		}
		return w;
	}

	public static float height(List<Row> rows) {
		return HEADER + rows.size() * ROW + 8;
	}

	/** Draws the card at (0,0) with the given size; {@code icon} draws the header icon centred at the given point. */
	public static void draw(GuiGraphicsExtractor g, float w, float h, BiConsumer<GuiGraphicsExtractor, float[]> icon, String title, List<Row> rows) {
		HudStyle.card(g, 0, 0, w, h, 7);
		icon.accept(g, new float[]{19, HEADER / 2f});
		Fonts.draw(g, title, 34, HEADER / 2f - TITLE / 2f, TITLE, Theme.TEXT, false);
		float y = HEADER;
		for (Row r : rows) {
			float x = 12;
			float cy = y + ROW / 2f;
			if (r.bar != 0) {
				Render2D.rect(g, x, cy - 6.5f, 2.5f, 13, 1.25f, r.bar | 0xFF000000);
				x += 8;
			}
			if (r.icon != null) {
				r.icon.accept(g, new float[]{x, cy - 6.5f});
				x += 18;
			}
			int nameColor = r.dim ? 0x66C9CAD6 : 0xFFC9CAD6;
			int valueColor = r.dim ? 0x66FFFFFF : Theme.TEXT;
			Fonts.draw(g, Fonts.trim(r.name, TEXT, false, w - x - 24 - Fonts.width(r.value, TEXT, true)), x, cy - TEXT / 2f, TEXT, nameColor, false);
			Fonts.drawRight(g, r.value, w - 12, cy - TEXT / 2f, TEXT, valueColor, true);
			y += ROW;
		}
	}

	/** "3s", "1m4s", "∞" (the reference's compact timer). */
	public static String compactTime(int ticks, boolean infinite) {
		if (infinite) {
			return "∞";
		}
		int secs = Math.max(0, (ticks + 19) / 20);
		if (secs < 60) {
			return secs + "s";
		}
		return secs / 60 + "m" + secs % 60 + "s";
	}
}
