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
import java.util.Set;


/**
 * Settings popups, rebuilt from the 1080p trailer frames:
 * <ul>
 * <li>general settings (gear, frame 06:56): a 367 px popup centred in the window just under the header; sections
 * separated by hairlines - Language dropdown, UI Scale slider with a caption, Accent Color with the dots on the label
 * row, Client Color swatch, the two blur checkboxes (checkbox on the right) with a shared caption;</li>
 * <li>module settings (frames 06:39, 07:13): gear icon + title, label-left / checkbox-right rows, sliders with the
 * value in accent and a ring knob, dropdowns; opened next to the module's card.</li>
 * </ul>
 * Layout units are 1080p pixels at UI scale 1,2 like the window.
 */
final class SettingsPanel {
	private static final float CLIENT_W = 367;
	private static final float MODULE_W = 240;
	private static final float PAD = 17;
	private static final float HEADER = 44;
	private static final float CLIENT_TOP = 24;
	private static final float LABEL = 14;
	private static final float CAPTION = 11;

	/** The area the popup lives in (the ClickGUI window, or the whole screen in the HUD editor), layout units. */
	interface Host {
		float areaX();

		float areaY();

		float areaW();

		float areaH();

		default float viewportW() {
			return areaX() + areaW();
		}

		default float viewportH() {
			return areaY() + areaH();
		}
	}

	private final Host screen;
	private final Animation anim = new Animation(0, 160, Easing.OUT_CUBIC);
	private Module module;
	private float anchorX = Float.NaN;
	private float anchorY;
	private boolean anchorRight;
	private float customX = Float.NaN;
	private float customY = Float.NaN;
	private boolean draggingPopup;
	private float dragDX;
	private float dragDY;
	private float px;
	private float py;
	private float pw;
	private float ph;
	private float scroll;
	private NumberSetting draggingSlider;
	private float sliderX;
	private float sliderW;
	private BindSetting listening;

	SettingsPanel(Host screen) {
		this.screen = screen;
	}

	void open(Module m) {
		module = m;
		anchorX = Float.NaN;
		customX = Float.NaN;
		customY = Float.NaN;
		draggingPopup = false;
		draggingSlider = null;
		scroll = 0;
		listening = null;
		anim.snapTo(0);
		anim.animateTo(1);
	}

	/** Opens next to a card: to its right (or left when {@code right} is false), top aligned with it. */
	void openAt(Module m, float cardX, float cardY, float cardW, boolean right) {
		open(m);
		anchorX = right ? cardX + cardW + 10 : cardX - 10;
		anchorRight = right;
		anchorY = cardY;
	}

	void close() {
		module = null;
		listening = null;
		draggingSlider = null;
		draggingPopup = false;
		customX = Float.NaN;
		customY = Float.NaN;
	}

	boolean isOpen() {
		return module != null;
	}

	boolean isClientSettings() {
		return module instanceof ClientSettings;
	}

	Module currentModule() {
		return module;
	}

	/** Popup rectangle {x, y, w, h} in GUI units, or null when closed (used by tests). */
	float[] boundsGui(float scale) {
		if (!isOpen()) {
			return null;
		}
		layout();
		return new float[]{px * scale, py * scale, pw * scale, ph * scale};
	}

	/** Setting row rectangle {x, y, w, h} in GUI units, or null when not open/visible (used by tests). */
	float[] rowBoundsGui(String settingName, float scale) {
		if (!isOpen()) {
			return null;
		}
		layout();
		float top = py + topInset();
		float y = top - scroll;
		for (Row r : rows()) {
			if (r.setting != null && !(r.setting instanceof CaptionMarker) && r.setting.getName().equalsIgnoreCase(settingName)) {
				return new float[]{(px + PAD) * scale, y * scale, (pw - PAD * 2) * scale, r.height * scale};
			}
			y += r.height;
		}
		return null;
	}

	/** All visible non-separator setting rows as {x, y, w, h} in GUI units (used by layout tests). */
	List<float[]> allRowBoundsGui(float scale) {
		List<float[]> out = new ArrayList<>();
		if (!isOpen()) {
			return out;
		}
		layout();
		float top = py + topInset();
		float y = top - scroll;
		for (Row r : rows()) {
			if (r.setting != null) {
				out.add(new float[]{(px + PAD) * scale, y * scale, (pw - PAD * 2) * scale, r.height * scale});
			}
			y += r.height;
		}
		return out;
	}

	/** Centre {x, y} of the header close button in GUI units, or null if no header / closed. */
	float[] closeButtonCenterGui(float scale) {
		if (!isOpen() || !header()) {
			return null;
		}
		layout();
		return new float[]{(px + pw - PAD - 7) * scale, (py + HEADER / 2f + 1) * scale};
	}

	/** Centre {x, y} of an accent preset dot in ClientSettings in GUI units, or null if unavailable. */
	float[] accentPresetCenterGui(int index, float scale) {
		if (!isClientSettings() || index < 0 || index >= ClientSettings.ACCENT_PRESETS.length) {
			return null;
		}
		float[] row = rowBoundsGui("Accent Color", 1f);
		if (row == null) {
			return null;
		}
		int[] presets = ClientSettings.ACCENT_PRESETS;
		float sx = row[0] + row[2] - 5.5f - (presets.length - 1) * 27 + index * 27;
		return new float[]{sx * scale, (row[1] + 15) * scale};
	}

	private boolean header() {
		return !(module instanceof ClientSettings);
	}

	private float topInset() {
		return header() ? HEADER : CLIENT_TOP;
	}

	/** A row of the popup: a setting, or a hairline separator (setting == null). */
	private record Row(Setting<?> setting, float height) {
	}

	private List<Row> rows() {
		List<Row> out = new ArrayList<>();
		if (module instanceof ClientSettings cs) {
			// sections as in the reference; the blur checkboxes share one caption
			addRow(out, cs.uiScale);
			sep(out);
			addRow(out, cs.accent);
			sep(out);
			addRow(out, cs.clientColor);
			sep(out);
			addRow(out, cs.menuBlur);
			addRow(out, cs.hudBlur);
			out.add(new Row(new CaptionMarker("HUD Blur"), 40));
			sep(out);
			addRow(out, cs.panelOpacity);
			sep(out);
			addRow(out, cs.toggleNotifications);
			addRow(out, cs.preferVulkan);
			return out;
		}
		Set<Setting<?>> skip = Set.of();
		for (Setting<?> s : module.getSettings()) {
			if (s.isVisible() && !skip.contains(s)) {
				addRow(out, s);
			}
		}
		out.add(new Row(null, 13));
		addRow(out, module.getBind());
		return out;
	}

	private void addRow(List<Row> out, Setting<?> s) {
		out.add(new Row(s, rowHeight(s)));
	}

	private void sep(List<Row> out) {
		out.add(new Row(null, isClientSettings() ? 26 : 13));
	}

	/** Placeholder setting that only draws a caption. */
	private static final class CaptionMarker extends Setting<String> {
		CaptionMarker(String captionOf) {
			super(captionOf, "");
		}

		@Override
		public com.google.gson.JsonElement toJson() {
			return com.google.gson.JsonNull.INSTANCE;
		}

		@Override
		public boolean fromJson(com.google.gson.JsonElement element) {
			return false;
		}
	}

	private float rowHeight(Setting<?> s) {
		boolean client = isClientSettings();
		String cap = Lang.caption(s.getName());
		boolean showCap = client && cap != null && !(s instanceof BoolSetting);
		float capH = showCap ? (Fonts.width(cap, CAPTION, false) > pw() - PAD * 2 ? 36 : 24) : 0;
		return switch (s) {
			case NumberSetting n -> (client ? 40 : 46) + capH;
			case ModeSetting m -> 66;
			case ColorSetting c -> (client ? 30 : 30) + capH;
			default -> client ? 30 : 29;
		};
	}

	private float pw() {
		if (isClientSettings()) {
			return CLIENT_W;
		}
		float w = Math.max(MODULE_W, Fonts.width(Lang.settingsTitle(module), 14, true) + PAD * 2 + 48);
		for (Setting<?> s : module.getSettings()) {
			if (s.isVisible() && s instanceof BoolSetting) {
				w = Math.max(w, Fonts.width(label(s), LABEL, false) + PAD * 2 + 30);
			}
		}
		return Math.min(320, w);
	}

	private void layout() {
		float content = 0;
		for (Row r : rows()) {
			content += r.height;
		}
		pw = pw();
		float maxH = screen.areaH() - 50;
		ph = Math.min(maxH, topInset() + content + 14);
		if (!Float.isNaN(customX) && !Float.isNaN(customY)) {
			px = Math.max(8, Math.min(Math.max(8, screen.viewportW() - pw - 8), customX));
			py = Math.max(8, Math.min(Math.max(8, screen.viewportH() - ph - 8), customY));
		} else if (isClientSettings()) {
			// centred in the window right under the header (frame 06:56)
			px = screen.areaX() + (screen.areaW() - pw) / 2f;
			py = screen.areaY() + 37;
		} else if (!Float.isNaN(anchorX)) {
			px = anchorRight ? anchorX : anchorX - pw;
			py = anchorY;
			px = Math.max(screen.areaX() + 10, Math.min(screen.areaX() + screen.areaW() - pw - 10, px));
			py = Math.max(screen.areaY() + 10, Math.min(screen.areaY() + screen.areaH() - ph - 10, py));
		} else {
			px = screen.areaX() + (screen.areaW() - pw) / 2f;
			py = screen.areaY() + (screen.areaH() - ph) / 2f;
		}
	}

	void draw(GuiGraphicsExtractor g, float mx, float my, float alpha) {
		layout();
		float t = anim.getFloat();
		float a = alpha * t;
		float slide = (1 - t) * -8;
		g.pose().pushMatrix();
		g.pose().translate(0, slide);

		Render2D.shadow(g, px, py + 10, pw, ph, 10, 28, ColorUtil.multiplyAlpha(0xA0000000, a));
		Render2D.rect(g, px, py, pw, ph, 10, ColorUtil.multiplyAlpha(Theme.POPUP, a));
		Render2D.outline(g, px, py, pw, ph, 10, 1, ColorUtil.multiplyAlpha(0x12FFFFFF, a));

		float top = py + topInset();
		if (header()) {
			Icons.gear(g, px + PAD + 6, py + HEADER / 2f + 1, ColorUtil.multiplyAlpha(Theme.ICON, a), ColorUtil.multiplyAlpha(Theme.POPUP | 0xFF000000, a));
			String title = Lang.settingsTitle(module);
			Fonts.draw(g, Fonts.trim(title, 14, true, pw - PAD * 2 - 40), px + PAD + 20, py + HEADER / 2f - 6.5f, 14,
					ColorUtil.multiplyAlpha(Theme.TEXT, a), true);
			boolean closeHover = ClickGuiScreen.inside(mx, my, px + pw - PAD - 16, py + 13, 18, 18);
			Icons.close(g, px + pw - PAD - 7, py + HEADER / 2f + 1, ColorUtil.multiplyAlpha(closeHover ? Theme.TEXT : Theme.ICON, a));
		} else {
			// subtle grab pill for dragging ClientSettings
			boolean handleHover = ClickGuiScreen.inside(mx, my, px, py, pw, CLIENT_TOP);
			Render2D.rect(g, px + pw / 2f - 18, py + 10, 36, 3, 1.5f, ColorUtil.multiplyAlpha(handleHover || draggingPopup ? 0x55FFFFFF : 0x26FFFFFF, a));
		}

		float bodyY = top;
		float bodyH = py + ph - 8 - bodyY;
		float content = 0;
		List<Row> rows = rows();
		for (Row r : rows) {
			content += r.height;
		}
		scroll = Math.max(0, Math.min(Math.max(0, content - bodyH), scroll));
		g.enableScissor((int) Math.floor(px), (int) Math.floor(bodyY), (int) Math.ceil(px + pw), (int) Math.ceil(bodyY + bodyH));
		float y = bodyY - scroll;
		for (Row r : rows) {
			if (y + r.height >= bodyY - 2 && y <= bodyY + bodyH + 2) {
				if (r.setting == null) {
					Render2D.rect(g, px + PAD, y + r.height / 2f, pw - PAD * 2, 1, 0, ColorUtil.multiplyAlpha(Theme.SEPARATOR, a));
				} else {
					drawRow(g, r.setting, px + PAD, y, pw - PAD * 2, mx, my - slide, a);
				}
			}
			y += r.height;
		}
		g.disableScissor();
		g.pose().popMatrix();
	}

	private static String label(Setting<?> st) {
		return Lang.t(st.getName());
	}

	private void drawCaption(GuiGraphicsExtractor g, String text, float x, float y, float w, float a) {
		int c = ColorUtil.multiplyAlpha(Theme.TEXT_3, a);
		if (Fonts.width(text, CAPTION, false) <= w) {
			Fonts.draw(g, text, x, y, CAPTION, c, false);
			return;
		}
		// two lines, split on the last space that fits
		int cut = text.length();
		while (cut > 0 && (text.charAt(cut - 1) != ' ' || Fonts.width(text.substring(0, cut - 1), CAPTION, false) > w)) {
			cut--;
		}
		if (cut <= 0) {
			Fonts.draw(g, Fonts.trim(text, CAPTION, false, w), x, y, CAPTION, c, false);
			return;
		}
		Fonts.draw(g, text.substring(0, cut - 1), x, y, CAPTION, c, false);
		Fonts.draw(g, Fonts.trim(text.substring(cut), CAPTION, false, w), x, y + 14, CAPTION, c, false);
	}

	private void drawRow(GuiGraphicsExtractor g, Setting<?> st, float x, float y, float w, float mx, float my, float a) {
		int text = ColorUtil.multiplyAlpha(Theme.TEXT, a);
		boolean client = isClientSettings();
		String cap = client ? Lang.caption(st.getName()) : null;
		switch (st) {
			case CaptionMarker c -> drawCaption(g, Lang.caption(c.getName()), x, y + 2, w, a);
			case BoolSetting b -> {
				Fonts.draw(g, label(b), x, y + (client ? 8 : 7), LABEL, b.isEnabled() || client ? text : ColorUtil.multiplyAlpha(Theme.TEXT_2, a), false);
				drawCheckbox(g, x + w - 17, y + (client ? 6 : 5.5f), b.isEnabled(), a);
			}
			case NumberSetting n -> {
				Fonts.draw(g, label(n), x, y + 5, LABEL, text, false);
				Fonts.drawRight(g, formatNumber(n), x + w, y + 5, LABEL, ColorUtil.multiplyAlpha(Theme.accent2(), a), false);
				float ty = y + 28;
				Render2D.rect(g, x, ty, w, 3, 1.5f, ColorUtil.multiplyAlpha(Theme.TRACK, a));
				float fw = (float) (w * n.getProgress());
				Render2D.rect(g, x, ty, fw, 3, 1.5f, ColorUtil.multiplyAlpha(Theme.accent(), a));
				// ring knob: accent stroke, dark centre
				Render2D.circle(g, x + fw, ty + 1.5f, 6.5f, ColorUtil.multiplyAlpha(Theme.accent(), a));
				Render2D.circle(g, x + fw, ty + 1.5f, 4.2f, ColorUtil.multiplyAlpha(Theme.POPUP | 0xFF000000, a));
				if (cap != null) {
					drawCaption(g, cap, x, y + 44, w, a);
				}
			}
			case ModeSetting m -> {
				Fonts.draw(g, label(m), x, y + 4, LABEL, text, false);
				boolean hover = ClickGuiScreen.inside(mx, my, x, y + 24, w, 36);
				Render2D.rect(g, x, y + 24, w, 36, 6, ColorUtil.multiplyAlpha(Theme.INSET, a));
				Render2D.outline(g, x, y + 24, w, 36, 6, 1, ColorUtil.multiplyAlpha(hover ? 0x1CFFFFFF : 0x0AFFFFFF, a));
				Fonts.draw(g, Lang.mode(m.get()), x + 10, y + 24 + 11.5f, 13, text, false);
				Icons.chevronDown(g, x + w - 16, y + 24 + 18, ColorUtil.multiplyAlpha(Theme.ICON, a));
			}
			case ColorSetting c -> {
				Fonts.draw(g, label(c), x, y + 8, LABEL, text, false);
				if (module instanceof ClientSettings cs && c == cs.accent) {
					// dots on the label row, right aligned (frame 06:56)
					int[] presets = ClientSettings.ACCENT_PRESETS;
					float sx = x + w - 5.5f - (presets.length - 1) * 27;
					for (int preset : presets) {
						boolean sel = (preset & 0xFFFFFF) == (c.argb() & 0xFFFFFF);
						if (sel) {
							Render2D.circle(g, sx, y + 15, 8.5f, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
							Render2D.circle(g, sx, y + 15, 7, ColorUtil.multiplyAlpha(Theme.POPUP | 0xFF000000, a));
						}
						Render2D.circle(g, sx, y + 15, 5.5f, ColorUtil.multiplyAlpha(preset, a));
						sx += 27;
					}
				} else {
					Render2D.rect(g, x + w - 38, y + 4, 38, 22, 4, ColorUtil.multiplyAlpha(c.argb() | 0xFF000000, a));
				}
				if (cap != null) {
					drawCaption(g, cap, x, y + 34, w, a);
				}
			}
			case BindSetting b -> {
				Fonts.draw(g, label(b), x, y + 8, LABEL, text, false);
				String v = listening == b ? Lang.t("Press a key...") : Hotkeys.keyName(b.key());
				float vw = Fonts.width(v, 12, false) + 16;
				float vx = x + w - vw;
				Render2D.rect(g, vx, y + 5, vw, 21, 5, ColorUtil.multiplyAlpha(listening == b ? ColorUtil.withAlpha(Theme.accent(), 0x70) : Theme.INSET, a));
				Fonts.drawCentered(g, v, vx + vw / 2f, y + 10, 12, text, false);
			}
			default -> {
			}
		}
	}

	private static void drawCheckbox(GuiGraphicsExtractor g, float x, float y, boolean on, float a) {
		float s = 17;
		if (on) {
			Render2D.rect(g, x, y, s, s, 4, ColorUtil.multiplyAlpha(Theme.accent(), a));
			Icons.check(g, x + s / 2f, y + s / 2f, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
		} else {
			Render2D.rect(g, x, y, s, s, 4, ColorUtil.multiplyAlpha(0xFF24232B, a));
		}
	}

	private static String formatNumber(NumberSetting n) {
		String v = n.format();
		return v;
	}

	private Row rowAt(float mx, float my, float[] rowYOut) {
		float top = py + topInset();
		if (my < top || my > py + ph) {
			return null;
		}
		float y = top - scroll;
		for (Row r : rows()) {
			if (my >= y && my < y + r.height) {
				rowYOut[0] = y;
				return r;
			}
			y += r.height;
		}
		return null;
	}

	private void startDrag(float mx, float my) {
		draggingPopup = true;
		dragDX = mx - px;
		dragDY = my - py;
	}

	boolean mouseClicked(float mx, float my, int button) {
		layout();
		if (!ClickGuiScreen.inside(mx, my, px, py, pw, ph)) {
			return false;
		}
		if (header() && button == InputConstants.MOUSE_BUTTON_LEFT && ClickGuiScreen.inside(mx, my, px + pw - PAD - 16, py + 13, 18, 18)) {
			close();
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT
				&& (my < py + topInset() || my > py + ph - 10 || mx < px + PAD || mx > px + pw - PAD)) {
			startDrag(mx, my);
			return true;
		}
		float[] ry = new float[1];
		Row row = rowAt(mx, my, ry);
		float x = px + PAD;
		float w = pw - PAD * 2;
		if (row == null || row.setting == null || row.setting instanceof CaptionMarker) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				startDrag(mx, my);
			}
			return true;
		}
		if (row.setting instanceof ModeSetting m) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
				m.cycle(button != InputConstants.MOUSE_BUTTON_RIGHT);
			}
			return true;
		}
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return true;
		}
		switch (row.setting) {
			case BoolSetting b -> b.toggle();
			case NumberSetting n -> {
				draggingSlider = n;
				sliderX = x;
				sliderW = w;
				n.setProgress((mx - x) / w);
			}
			case ColorSetting c -> {
				int[] presets = ClientSettings.ACCENT_PRESETS;
				if (module instanceof ClientSettings cs && c == cs.accent) {
					float sx = x + w - 5.5f - (presets.length - 1) * 27;
					for (int preset : presets) {
						if (ClickGuiScreen.inside(mx, my, sx - 10, ry[0] + 5, 20, 20)) {
							c.set(preset);
							return true;
						}
						sx += 27;
					}
					startDrag(mx, my);
				} else if (mx >= x + w - 40) {
					// swatch: step through the presets and the reference yellow
					int cur = -1;
					for (int i = 0; i < presets.length; i++) {
						if ((presets[i] & 0xFFFFFF) == (c.argb() & 0xFFFFFF)) {
							cur = i;
						}
					}
					c.set(cur + 1 >= presets.length ? 0xFFFFE135 : presets[cur + 1]);
				} else {
					startDrag(mx, my);
				}
			}
			case BindSetting b -> listening = listening == b ? null : b;
			default -> {
			}
		}
		return true;
	}

	boolean mouseDragged(float mx, float my) {
		if (draggingPopup) {
			customX = Math.max(8, Math.min(Math.max(8, screen.viewportW() - pw - 8), mx - dragDX));
			customY = Math.max(8, Math.min(Math.max(8, screen.viewportH() - ph - 8), my - dragDY));
			px = customX;
			py = customY;
			return true;
		}
		if (draggingSlider != null) {
			draggingSlider.setProgress((mx - sliderX) / sliderW);
			return true;
		}
		return false;
	}

	void mouseReleased() {
		draggingSlider = null;
		draggingPopup = false;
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
