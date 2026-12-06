package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.setting.Setting;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings popups as in the reference: the client popup drops from the gear (Language dropdown, UI Scale slider with
 * a caption, accent dots, Client Color swatch, blur checkboxes); a module popup ("Target HUD Settings") has a cube
 * icon + title header, square checkboxes and thin sliders with the value in accent colour.
 */
final class SettingsPanel {
	private static final float CLIENT_W = 280;
	private static final float MODULE_W = 250;
	private static final float PAD = 16;
	private static final float HEADER = 40;

	private final ClickGuiScreen screen;
	private final Animation anim = new Animation(0, 160, Easing.OUT_CUBIC);
	private Module module;
	private float px;
	private float py;
	private float pw;
	private float ph;
	private float scroll;
	private NumberSetting draggingSlider;
	private float sliderX;
	private float sliderW;
	private BindSetting listening;

	SettingsPanel(ClickGuiScreen screen) {
		this.screen = screen;
	}

	void open(Module m) {
		module = m;
		scroll = 0;
		listening = null;
		anim.snapTo(0);
		anim.animateTo(1);
	}

	void close() {
		module = null;
		listening = null;
		draggingSlider = null;
	}

	boolean isOpen() {
		return module != null;
	}

	boolean isClientSettings() {
		return module instanceof ClientSettings;
	}

	private boolean header() {
		return !(module instanceof ClientSettings);
	}

	private List<Setting<?>> rows() {
		List<Setting<?>> out = new ArrayList<>();
		for (Setting<?> s : module.getSettings()) {
			if (s.isVisible()) {
				out.add(s);
			}
		}
		if (!(module instanceof ClientSettings)) {
			out.add(module.getBind());
		}
		return out;
	}

	private static float rowHeight(Setting<?> s) {
		return switch (s) {
			case NumberSetting n -> Lang.caption(n.getName()) != null ? 58 : 44;
			case ColorSetting c -> 50;
			case ModeSetting m -> 60;
			default -> 30;
		};
	}

	private void layout() {
		float content = 0;
		for (Setting<?> s : rows()) {
			content += rowHeight(s);
		}
		pw = isClientSettings() ? CLIENT_W : MODULE_W;
		ph = Math.min(ClickGuiScreen.H - 40, (header() ? HEADER : 10) + content + 12);
		if (isClientSettings()) {
			// drops down from the gear icon, right-aligned to it
			px = screen.gearX() + 14 - pw;
			py = screen.gearY() + 20;
		} else {
			px = screen.winX() + (ClickGuiScreen.W - pw) / 2f;
			py = screen.winY() + (ClickGuiScreen.H - ph) / 2f;
		}
	}

	void draw(GuiGraphicsExtractor g, float mx, float my, float alpha) {
		layout();
		float t = anim.getFloat();
		float a = alpha * t;
		float slide = (1 - t) * -8;
		g.pose().pushMatrix();
		g.pose().translate(0, slide);

		Render2D.shadow(g, px, py + 8, pw, ph, 13, 24, ColorUtil.multiplyAlpha(0x90000000, a));
		Render2D.rect(g, px, py, pw, ph, 13, ColorUtil.multiplyAlpha(Theme.POPUP, a));
		Render2D.outline(g, px, py, pw, ph, 13, 1, ColorUtil.multiplyAlpha(0x16FFFFFF, a));

		float top = py + 10;
		if (header()) {
			Icons.cube(g, px + PAD + 7, py + HEADER / 2f, ColorUtil.multiplyAlpha(Theme.accent2(), a));
			String title = module.getName() + " Settings";
			Fonts.draw(g, Fonts.trim(title, 13, true, pw - PAD * 2 - 40), px + PAD + 22, py + HEADER / 2f - 6, 13,
					ColorUtil.multiplyAlpha(Theme.TEXT, a), true);
			boolean closeHover = ClickGuiScreen.inside(mx, my, px + pw - PAD - 18, py + 11, 18, 18);
			Icons.close(g, px + pw - PAD - 9, py + 20, ColorUtil.multiplyAlpha(closeHover ? Theme.TEXT : Theme.ICON, a));
			top = py + HEADER;
		}

		float bodyY = top;
		float bodyH = py + ph - 8 - bodyY;
		float content = 0;
		List<Setting<?>> rows = rows();
		for (Setting<?> s : rows) {
			content += rowHeight(s);
		}
		scroll = Math.max(0, Math.min(Math.max(0, content - bodyH), scroll));
		g.enableScissor((int) Math.floor(px), (int) Math.floor(bodyY), (int) Math.ceil(px + pw), (int) Math.ceil(bodyY + bodyH));
		float y = bodyY - scroll;
		for (Setting<?> st : rows) {
			float rh = rowHeight(st);
			if (y + rh >= bodyY - 2 && y <= bodyY + bodyH + 2) {
				drawRow(g, st, px + PAD, y, pw - PAD * 2, mx, my - slide, a);
			}
			y += rh;
		}
		g.disableScissor();
		g.pose().popMatrix();
	}

	private static String label(Setting<?> st) {
		return Lang.t(st.getName());
	}

	private void drawRow(GuiGraphicsExtractor g, Setting<?> st, float x, float y, float w, float mx, float my, float a) {
		int text = ColorUtil.multiplyAlpha(Theme.TEXT, a);
		switch (st) {
			case BoolSetting b -> {
				if (module instanceof ClientSettings cs && b == cs.clientColorOn) {
					// "Client Color": label, switch and colour swatch on the right
					Fonts.draw(g, label(b), x, y + 9, 13, text, false);
					float sx = x + w - 34;
					Render2D.rect(g, sx, y + 6, 34, 18, 6, ColorUtil.multiplyAlpha(cs.clientColor.argb() | 0xFF000000, a));
					Render2D.outline(g, sx, y + 6, 34, 18, 6, 1, ColorUtil.multiplyAlpha(0x30FFFFFF, a));
					float tx = sx - 10 - 30;
					float on = b.isEnabled() ? 1 : 0;
					Render2D.rect(g, tx, y + 7, 30, 16, 8, ColorUtil.multiplyAlpha(on > 0 ? Theme.accent() : Theme.TOGGLE_OFF, a));
					Render2D.circle(g, tx + 8 + 14 * on, y + 15, 5.5f, ColorUtil.multiplyAlpha(on > 0 ? 0xFFFFFFFF : Theme.KNOB_OFF, a));
					return;
				}
				drawCheckbox(g, x, y + 7, b.isEnabled(), a);
				Fonts.draw(g, label(b), x + 26, y + 9, 13, text, false);
			}
			case NumberSetting n -> {
				Fonts.draw(g, label(n), x, y + 6, 13, text, false);
				Fonts.drawRight(g, formatNumber(n), x + w, y + 6, 13, ColorUtil.multiplyAlpha(Theme.accent2(), a), false);
				float ty = y + 28;
				Render2D.rect(g, x, ty, w, 4, 2, ColorUtil.multiplyAlpha(Theme.TRACK, a));
				float fw = (float) (w * n.getProgress());
				Render2D.rect(g, x, ty, fw, 4, 2, ColorUtil.multiplyAlpha(Theme.accent(), a));
				Render2D.circle(g, x + fw, ty + 2, 6, ColorUtil.multiplyAlpha(Theme.accent(), a));
				Render2D.circle(g, x + fw, ty + 2, 2, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
				String caption = Lang.caption(n.getName());
				if (caption != null) {
					Fonts.draw(g, Fonts.trim(caption, 11, false, w), x, y + 39, 11, ColorUtil.multiplyAlpha(Theme.TEXT_2, a), false);
				}
			}
			case ModeSetting m -> {
				Fonts.draw(g, label(m), x, y + 6, 13, text, false);
				boolean hover = ClickGuiScreen.inside(mx, my, x, y + 22, w, 32);
				Render2D.rect(g, x, y + 22, w, 32, 6, ColorUtil.multiplyAlpha(Theme.INSET, a));
				Render2D.outline(g, x, y + 22, w, 32, 6, 1, ColorUtil.multiplyAlpha(hover ? 0x22FFFFFF : 0x10FFFFFF, a));
				Fonts.draw(g, m.get(), x + 12, y + 33, 13, text, false);
				Icons.chevronDown(g, x + w - 16, y + 38, ColorUtil.multiplyAlpha(Theme.ICON, a));
			}
			case ColorSetting c -> {
				Fonts.draw(g, label(c), x, y + 6, 13, text, false);
				Render2D.rect(g, x + w - 34, y + 3, 34, 18, 6, ColorUtil.multiplyAlpha(c.argb() | 0xFF000000, a));
				Render2D.outline(g, x + w - 34, y + 3, 34, 18, 6, 1, ColorUtil.multiplyAlpha(0x30FFFFFF, a));
				float sx = x + 6;
				for (int preset : ClientSettings.ACCENT_PRESETS) {
					boolean sel = (preset & 0xFFFFFF) == (c.argb() & 0xFFFFFF);
					if (sel) {
						Render2D.outline(g, sx - 8.5f, y + 27.5f, 17, 17, 8.5f, 1.4f, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
					}
					Render2D.circle(g, sx, y + 36, 5.5f, ColorUtil.multiplyAlpha(preset, a));
					sx += 19;
				}
			}
			case BindSetting b -> {
				Fonts.draw(g, label(b), x, y + 9, 13, text, false);
				String v = listening == b ? Lang.t("Press a key...") : Hotkeys.keyName(b.key());
				float vw = Fonts.width(v, 12, false) + 16;
				float vx = x + w - vw;
				Render2D.rect(g, vx, y + 5, vw, 20, 6, ColorUtil.multiplyAlpha(listening == b ? ColorUtil.withAlpha(Theme.accent(), 0x70) : Theme.INSET, a));
				Fonts.drawCentered(g, v, vx + vw / 2f, y + 9.5f, 12, text, false);
			}
			default -> {
			}
		}
	}

	private static void drawCheckbox(GuiGraphicsExtractor g, float x, float y, boolean on, float a) {
		if (on) {
			Render2D.rect(g, x, y, 16, 16, 3.5f, ColorUtil.multiplyAlpha(Theme.accent(), a));
			Icons.check(g, x + 8, y + 8, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
		} else {
			Render2D.rect(g, x, y, 16, 16, 3.5f, ColorUtil.multiplyAlpha(Theme.INSET, a));
			Render2D.outline(g, x, y, 16, 16, 3.5f, 1.2f, ColorUtil.multiplyAlpha(0x40FFFFFF, a));
		}
	}

	private static String formatNumber(NumberSetting n) {
		String v = n.format();
		return Lang.russian() ? v.replace('.', ',') : v;
	}

	private Setting<?> rowAt(float mx, float my, float[] rowYOut) {
		float top = header() ? py + HEADER : py + 10;
		if (my < top || my > py + ph) {
			return null;
		}
		float y = top - scroll;
		for (Setting<?> st : rows()) {
			float rh = rowHeight(st);
			if (my >= y && my < y + rh) {
				rowYOut[0] = y;
				return st;
			}
			y += rh;
		}
		return null;
	}

	boolean mouseClicked(float mx, float my, int button) {
		layout();
		if (!ClickGuiScreen.inside(mx, my, px, py, pw, ph)) {
			return false;
		}
		if (header() && ClickGuiScreen.inside(mx, my, px + pw - PAD - 18, py + 11, 18, 18)) {
			close();
			return true;
		}
		float[] ry = new float[1];
		Setting<?> st = rowAt(mx, my, ry);
		float x = px + PAD;
		float w = pw - PAD * 2;
		if (st == null) {
			return true;
		}
		switch (st) {
			case BoolSetting b -> {
				if (module instanceof ClientSettings cs && b == cs.clientColorOn && mx >= x + w - 34) {
					int[] p = ClientSettings.ACCENT_PRESETS;
					int cur = 0;
					for (int i = 0; i < p.length; i++) {
						if ((p[i] & 0xFFFFFF) == (cs.clientColor.argb() & 0xFFFFFF)) {
							cur = i + 1;
						}
					}
					cs.clientColor.set(cur >= p.length ? 0xFFFFEE00 : p[cur]);
				} else {
					b.toggle();
				}
			}
			case NumberSetting n -> {
				draggingSlider = n;
				sliderX = x;
				sliderW = w;
				n.setProgress((mx - x) / w);
			}
			case ModeSetting m -> m.cycle(button != 1);
			case ColorSetting c -> {
				float sx = x + 6;
				for (int preset : ClientSettings.ACCENT_PRESETS) {
					if (ClickGuiScreen.inside(mx, my, sx - 9, ry[0] + 27, 18, 18)) {
						c.set(preset);
						return true;
					}
					sx += 19;
				}
			}
			case BindSetting b -> listening = listening == b ? null : b;
			default -> {
			}
		}
		return true;
	}

	boolean mouseDragged(float mx, float my) {
		if (draggingSlider != null) {
			draggingSlider.setProgress((mx - sliderX) / sliderW);
			return true;
		}
		return false;
	}

	void mouseReleased() {
		draggingSlider = null;
	}

	void scroll(double amount) {
		scroll -= (float) amount * 30f;
	}

	boolean keyPressed(int key) {
		if (listening == null) {
			return false;
		}
		if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) {
			listening.set(BindSetting.NONE);
		} else {
			listening.set(key);
		}
		listening = null;
		return true;
	}
}
