package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.render.Ui;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * HUD editor after the reference (06:59-07:15): world dimmed, faint 40 px grid, widgets draggable with magnetic
 * snapping to screen edges, centre lines and other widgets' edges (accent guide lines), Alt for free movement,
 * right click opens the widget's settings, the x on a widget hides it. Works in 1080p reference pixels like the HUD.
 */
public class HudEditorScreen extends Screen {
	private static final float SNAP = 8;

	private final @Nullable Screen parent;
	private HudModule dragging;
	private float offX;
	private float offY;
	private Float guideX;
	private Float guideY;

	public HudEditorScreen(@Nullable Screen parent) {
		super(Component.literal("HUD Editor"));
		this.parent = parent;
	}

	private static float k() {
		return Ui.px();
	}

	private int vw() {
		return Math.round(width / k());
	}

	private int vh() {
		return Math.round(height / k());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, width, height, 0xA60A0A10);
		float k = k();
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		for (int x = 40; x < vw(); x += 40) {
			Render2D.rect(g, x, 0, 1, vh(), 0, 0x0DFFFFFF);
		}
		for (int y = 40; y < vh(); y += 40) {
			Render2D.rect(g, 0, y, vw(), 1, 0, 0x0DFFFFFF);
		}
		g.pose().popMatrix();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		float k = k();
		float mx = mouseX / k;
		float my = mouseY / k;
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		if (dragging != null) {
			if (guideX != null) {
				Render2D.rect(g, guideX - 0.5f, 0, 1.5f, vh(), 0, ColorUtil.withAlpha(Theme.accent(), 0xE0));
			}
			if (guideY != null) {
				Render2D.rect(g, 0, guideY - 0.5f, vw(), 1.5f, 0, ColorUtil.withAlpha(Theme.accent(), 0xE0));
			}
		}
		HudModule hovered = elementAt(mx, my);
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m instanceof HudModule hud && hud.isEnabled()) {
				float x = hud.getX(vw());
				float y = hud.getY(vh());
				float w = hud.getScaledWidth();
				float h = hud.getScaledHeight();
				boolean active = hud == hovered || hud == dragging;
				Render2D.outline(g, x - 3, y - 3, w + 6, h + 6, 12, active ? 1.5f : 1,
						active ? Theme.accent() : 0x40FFFFFF);
				if (active) {
					// anchor (+) and hide (x) handles on the top edge
					Render2D.circle(g, x + w - 4, y - 3, 8, Theme.POPUP | 0xFF000000);
					Icons.close(g, x + w - 4, y - 3, Theme.TEXT);
					Render2D.circle(g, x + w - 24, y - 3, 8, Theme.POPUP | 0xFF000000);
					Icons.line(g, x + w - 28, y - 3, x + w - 20, y - 3, 1.5f, Theme.TEXT);
					Icons.line(g, x + w - 24, y - 7, x + w - 24, y + 1, 1.5f, Theme.TEXT);
					float lw = Fonts.width(hud.getName(), 12, true) + 16;
					float ly = y - 30 < 0 ? y + h + 8 : y - 30;
					Render2D.rect(g, x - 3, ly, lw, 22, 6, Theme.accent());
					Fonts.draw(g, hud.getName(), x + 5, ly + 5, 12, 0xFFFFFFFF, true);
				}
			}
		}
		String hint = Lang.russian() ? "Удерживайте ALT для свободного перемещения" : "Hold ALT for free movement";
		Fonts.drawCentered(g, hint, vw() / 2f, vh() - 40, 13, 0xCCFFFFFF, false);
		g.pose().popMatrix();
	}

	private @Nullable HudModule elementAt(float mx, float my) {
		HudModule found = null;
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m instanceof HudModule hud && hud.isEnabled()) {
				float x = hud.getX(vw());
				float y = hud.getY(vh());
				if (mx >= x - 3 && mx <= x + hud.getScaledWidth() + 3 && my >= y - 11 && my <= y + hud.getScaledHeight() + 3) {
					found = hud;
				}
			}
		}
		return found;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		float mx = (float) event.x() / k();
		float my = (float) event.y() / k();
		HudModule hud = elementAt(mx, my);
		if (hud == null) {
			return true;
		}
		float x = hud.getX(vw());
		float y = hud.getY(vh());
		float w = hud.getScaledWidth();
		if (Math.hypot(mx - (x + w - 4), my - (y - 3)) <= 8) {
			hud.setEnabled(false);
			return true;
		}
		if (event.button() == 1) {
			minecraft.gui.setScreen(ClickGuiScreen.withSettings(hud));
			return true;
		}
		dragging = hud;
		offX = mx - x;
		offY = my - y;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) {
			return true;
		}
		float mx = (float) event.x() / k();
		float my = (float) event.y() / k();
		float w = dragging.getScaledWidth();
		float h = dragging.getScaledHeight();
		float x = mx - offX;
		float y = my - offY;
		guideX = null;
		guideY = null;
		if (!event.hasAltDown()) {
			float[] xs = snapTargets(true);
			float[] ys = snapTargets(false);
			float[] sx = snap(x, w, xs);
			x = sx[0];
			if (sx[1] >= 0) {
				guideX = sx[1];
			}
			float[] sy = snap(y, h, ys);
			y = sy[0];
			if (sy[1] >= 0) {
				guideY = sy[1];
			}
		}
		dragging.setPosition(x, y, vw(), vh());
		return true;
	}

	/** Screen edges, centre and other widgets' edges/centres along one axis. */
	private float[] snapTargets(boolean horizontal) {
		java.util.List<Float> t = new java.util.ArrayList<>();
		int size = horizontal ? vw() : vh();
		t.add(0f);
		t.add((float) size);
		t.add(size / 2f);
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m instanceof HudModule hud && hud.isEnabled() && hud != dragging) {
				float p = horizontal ? hud.getX(vw()) : hud.getY(vh());
				float s = horizontal ? hud.getScaledWidth() : hud.getScaledHeight();
				t.add(p);
				t.add(p + s);
				t.add(p + s / 2f);
			}
		}
		float[] out = new float[t.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = t.get(i);
		}
		return out;
	}

	/** Returns {new position, guide line or -1}. Tries the start, centre and end of the widget against each target. */
	static float[] snap(float pos, float size, float[] targets) {
		float best = SNAP + 1;
		float result = pos;
		float guide = -1;
		float[] anchors = {0, size / 2f, size};
		for (float target : targets) {
			for (float an : anchors) {
				float d = Math.abs(pos + an - target);
				if (d < best && d <= SNAP) {
					best = d;
					result = target - an;
					guide = target;
				}
			}
		}
		return new float[]{result, guide};
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		guideX = null;
		guideY = null;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		VisualClient.get().saveConfig();
		minecraft.gui.setScreen(parent instanceof ClickGuiScreen ? new ClickGuiScreen() : parent);
	}
}
