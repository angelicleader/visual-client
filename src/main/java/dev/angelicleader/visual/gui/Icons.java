package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.render.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Vector icons (about 16 px) built from SDF rounded rects and line segments. (cx, cy) is the icon centre. */
public final class Icons {
	private Icons() {
	}

	/** Rounded line segment from (x0,y0) to (x1,y1). */
	public static void line(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float w, int c) {
		float len = (float) Math.hypot(x1 - x0, y1 - y0);
		float ang = (float) Math.atan2(y1 - y0, x1 - x0);
		g.pose().pushMatrix();
		g.pose().translate(x0, y0);
		g.pose().rotate(ang);
		Render2D.rect(g, -w / 2f, -w / 2f, len + w, w, w / 2f, c);
		g.pose().popMatrix();
	}

	private static void polyline(GuiGraphicsExtractor g, float cx, float cy, float s, float[][] pts, float w, int c) {
		for (int i = 0; i < pts.length - 1; i++) {
			line(g, cx + pts[i][0] * s, cy + pts[i][1] * s, cx + pts[i + 1][0] * s, cy + pts[i + 1][1] * s, w, c);
		}
	}

	/** Heartbeat / pulse mark (logo). size = width in px. */
	public static void pulse(GuiGraphicsExtractor g, float cx, float cy, float size, int c) {
		float s = size / 18f;
		Render2D.shadow(g, cx - 8 * s, cy - 4 * s, 16 * s, 8 * s, 4 * s, 8 * s, (c & 0xFFFFFF) | 0x50000000);
		float[][] pts = {{-9, 0}, {-4.5f, 0}, {-2.5f, -6}, {0.5f, 7}, {3, -2}, {4.5f, 0}, {9, 0}};
		polyline(g, cx, cy, s, pts, 2.2f * s, c);
	}

	public static void spark(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.shadow(g, cx - 4, cy - 4, 8, 8, 4, 6, (c & 0xFFFFFF) | 0x60000000);
		Render2D.circle(g, cx, cy, 3.6f, c);
		for (int i = 0; i < 8; i++) {
			double a = Math.PI / 4 * i;
			line(g, cx + (float) Math.cos(a) * 6, cy + (float) Math.sin(a) * 6, cx + (float) Math.cos(a) * 8, cy + (float) Math.sin(a) * 8, 1.6f, c);
		}
	}

	public static void search(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 7, cy - 7, 11, 11, 5.5f, 1.8f, c);
		line(g, cx + 2.5f, cy + 2.5f, cx + 6.5f, cy + 6.5f, 1.8f, c);
	}

	public static void gear(GuiGraphicsExtractor g, float cx, float cy, int c, int hole) {
		for (int i = 0; i < 4; i++) {
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate((float) Math.toRadians(45 * i));
			Render2D.rect(g, -1.8f, -8, 3.6f, 16, 1.2f, c);
			g.pose().popMatrix();
		}
		Render2D.circle(g, cx, cy, 5.6f, c);
		Render2D.circle(g, cx, cy, 2.4f, hole);
	}

	public static void sliders(GuiGraphicsExtractor g, float cx, float cy, int c) {
		for (int i = -1; i <= 1; i++) {
			float y = cy + i * 5;
			line(g, cx - 7, y, cx + 7, y, 1.6f, c);
			Render2D.circle(g, cx + i * -3.5f, y, 2.3f, c);
		}
	}

	/** Folded map (waypoints). */
	public static void map(GuiGraphicsExtractor g, float cx, float cy, int c) {
		float[][] pts = {{-7, -5}, {-2.5f, -7}, {2.5f, -5}, {7, -7}, {7, 5}, {2.5f, 7}, {-2.5f, 5}, {-7, 7}, {-7, -5}};
		polyline(g, cx, cy, 1, pts, 1.5f, c);
		line(g, cx - 2.5f, cy - 7, cx - 2.5f, cy + 5, 1.5f, c);
		line(g, cx + 2.5f, cy - 5, cx + 2.5f, cy + 7, 1.5f, c);
	}

	public static void cloud(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.circle(g, cx - 3.5f, cy + 1, 4, c);
		Render2D.circle(g, cx + 1.5f, cy - 1.5f, 5, c);
		Render2D.circle(g, cx + 5, cy + 2, 3.2f, c);
		Render2D.rect(g, cx - 7.5f, cy + 1, 15.5f, 4.2f, 2.1f, c);
	}

	/** Calendar (events schedule). */
	public static void calendar(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 7, cy - 6, 14, 13, 2.5f, 1.5f, c);
		line(g, cx - 6.5f, cy - 2, cx + 6.5f, cy - 2, 1.4f, c);
		line(g, cx - 3.5f, cy - 8, cx - 3.5f, cy - 5, 1.5f, c);
		line(g, cx + 3.5f, cy - 8, cx + 3.5f, cy - 5, 1.5f, c);
	}

	/** Hexagon with a ring (configs / settings, last dock button). */
	public static void hexGear(GuiGraphicsExtractor g, float cx, float cy, int c) {
		float[][] pts = new float[7][];
		for (int i = 0; i <= 6; i++) {
			double a = Math.PI / 3 * i - Math.PI / 2;
			pts[i] = new float[]{(float) Math.cos(a) * 7.5f, (float) Math.sin(a) * 7.5f};
		}
		polyline(g, cx, cy, 1, pts, 1.5f, c);
		Render2D.outline(g, cx - 2.8f, cy - 2.8f, 5.6f, 5.6f, 2.8f, 1.5f, c);
	}

	/** Bell (notification icon). */
	public static void bell(GuiGraphicsExtractor g, float cx, float cy, float s, int c) {
		Render2D.rect(g, cx - 5 * s, cy - 6 * s, 10 * s, 10 * s, 5 * s, c);
		Render2D.rect(g, cx - 7 * s, cy + 1.5f * s, 14 * s, 3 * s, 1.5f * s, c);
		Render2D.circle(g, cx, cy + 6.5f * s, 1.8f * s, c);
	}

	/** Person in a circle (Target HUD label). */
	public static void person(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 6, cy - 6, 12, 12, 6, 1.3f, c);
		Render2D.circle(g, cx, cy - 1.5f, 2, c);
		Render2D.rect(g, cx - 3.5f, cy + 1.8f, 7, 2.6f, 1.3f, c);
	}

	/** Stopwatch (Cooldowns). */
	public static void stopwatch(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 6, cy - 5, 12, 12, 6, 1.5f, c);
		line(g, cx, cy + 1, cx, cy - 2, 1.4f, c);
		line(g, cx - 2, cy - 7.5f, cx + 2, cy - 7.5f, 1.4f, c);
	}

	/** Flask (Potions). */
	public static void flask(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 5.5f, cy - 2, 11, 10, 5, 1.5f, c);
		line(g, cx - 1.8f, cy - 7, cx - 1.8f, cy - 2.5f, 1.4f, c);
		line(g, cx + 1.8f, cy - 7, cx + 1.8f, cy - 2.5f, 1.4f, c);
	}

	/** Command key (Keystrokes). */
	public static void command(GuiGraphicsExtractor g, float cx, float cy, int c) {
		for (int i = 0; i < 4; i++) {
			float sx = (i % 2 == 0) ? -1 : 1;
			float sy = (i / 2 == 0) ? -1 : 1;
			Render2D.outline(g, cx + sx * 4.2f - 2.2f, cy + sy * 4.2f - 2.2f, 4.4f, 4.4f, 2.2f, 1.2f, c);
		}
		Render2D.outline(g, cx - 2.2f, cy - 2.2f, 4.4f, 4.4f, 0.5f, 1.2f, c);
	}

	/** Small plus in a circle (enable a hidden HUD element in the editor). */
	public static void plus(GuiGraphicsExtractor g, float cx, float cy, int c) {
		line(g, cx - 4, cy, cx + 4, cy, 1.6f, c);
		line(g, cx, cy - 4, cx, cy + 4, 1.6f, c);
	}

	/** Grid (HUD editor segmented control). */
	public static void grid(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 5.5f, cy - 5.5f, 11, 11, 2, 1.3f, c);
		line(g, cx - 1.5f, cy - 5, cx - 1.5f, cy + 5, 1.2f, c);
		line(g, cx - 1.5f, cy, cx + 5, cy, 1.2f, c);
	}

	public static void palette(GuiGraphicsExtractor g, float cx, float cy, int c, int bg) {
		Render2D.circle(g, cx, cy, 7.5f, c);
		Render2D.circle(g, cx - 3, cy - 2.6f, 1.4f, bg);
		Render2D.circle(g, cx + 1, cy - 4, 1.4f, bg);
		Render2D.circle(g, cx + 4, cy - 1, 1.4f, bg);
		Render2D.circle(g, cx + 1.5f, cy + 3.5f, 2.2f, bg);
	}

	public static void dots(GuiGraphicsExtractor g, float cx, float cy, int c) {
		for (int i = -1; i <= 1; i++) {
			Render2D.circle(g, cx + i * 5.5f, cy, 1.7f, c);
		}
	}

	public static void close(GuiGraphicsExtractor g, float cx, float cy, int c) {
		line(g, cx - 4.5f, cy - 4.5f, cx + 4.5f, cy + 4.5f, 1.6f, c);
		line(g, cx - 4.5f, cy + 4.5f, cx + 4.5f, cy - 4.5f, 1.6f, c);
	}

	public static void check(GuiGraphicsExtractor g, float cx, float cy, int c) {
		line(g, cx - 4, cy, cx - 1.2f, cy + 3, 1.8f, c);
		line(g, cx - 1.2f, cy + 3, cx + 4.2f, cy - 3.2f, 1.8f, c);
	}

	public static void chevronDown(GuiGraphicsExtractor g, float cx, float cy, int c) {
		line(g, cx - 4, cy - 2, cx, cy + 2, 1.5f, c);
		line(g, cx, cy + 2, cx + 4, cy - 2, 1.5f, c);
	}

	/** Small cube (module icon in popup headers). */
	public static void cube(GuiGraphicsExtractor g, float cx, float cy, int c) {
		float[][] pts = {{0, -7}, {6, -3.5f}, {6, 3.5f}, {0, 7}, {-6, 3.5f}, {-6, -3.5f}, {0, -7}};
		polyline(g, cx, cy, 1, pts, 1.5f, c);
		line(g, cx - 6, cy - 3.5f, cx, cy, 1.5f, c);
		line(g, cx + 6, cy - 3.5f, cx, cy, 1.5f, c);
		line(g, cx, cy, cx, cy + 7, 1.5f, c);
	}

	/** Old icons still used by the HUD editor. */
	public static void target(GuiGraphicsExtractor g, float cx, float cy, int c) {
		Render2D.outline(g, cx - 6, cy - 6, 12, 12, 6, 1.5f, c);
		Render2D.circle(g, cx, cy, 2, c);
	}
}
