package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.LiquidGlass;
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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Floating Liquid Glass settings sheet for {@link LiquidGlassScreen}.
 * Opens cleanly alongside the main window, supports independent header dragging, smooth scrolling,
 * and dynamic {@link Setting#isVisible()} filtering across all setting types.
 */
public final class LiquidGlassSheet {
	public static final float MODULE_W = 276f;
	public static final float CLIENT_W = 350f;
	public static final float HEADER_H = 48f;
	public static final float RADIUS = 20f;
	static final float PAD = 18f;
	public static final float MARGIN = 10f;
	public static final float GAP_FROM_WINDOW = 14f;

	private static final float TITLE_SIZE = 15f;
	private static final float LABEL_SIZE = 13.5f;
	private static final float VALUE_SIZE = 12.5f;
	private static final float CLOSE_BTN = 24f;
	private static final float HEADER_SWITCH_W = 34f;
	private static final float HEADER_SWITCH_H = 20f;
	private static final float ROW_SWITCH_W = 34f;
	private static final float ROW_SWITCH_H = 20f;

	private static final int[] COLOR_CYCLE = {
			0xFFF0626E, 0xFFFF9F43, 0xFFFFE135, 0xFF6EE07A, 0xFF5EC4E6,
			0xFF5C8AFF, 0xFF8E6CF0, 0xFF6549DB, 0xFFE07AE8, 0xFFFFFFFF
	};

	interface Host {
		float winX();

		float winY();

		float winW();

		float winH();

		float viewW();

		float viewH();
	}

	private record Row(@Nullable Setting<?> setting, float height, boolean stackedMode) {
	}

	private final Host host;
	private final Animation openAnim = new Animation(0, 160, Easing.OUT_CUBIC);
	private final Animation headerToggleAnim = new Animation(0, 140, Easing.OUT_CUBIC);
	private final Map<BoolSetting, Animation> boolAnims = new HashMap<>();
	private final Map<Object, Animation> hoverAnims = new HashMap<>();

	private @Nullable Module module;
	private float customX = Float.NaN;
	private float customY = Float.NaN;
	private boolean draggingSheet;
	private float dragOffX;
	private float dragOffY;

	private float sx;
	private float sy;
	private float sw;
	private float sh;
	private float scroll;
	private float scrollTarget;
	private @Nullable NumberSetting draggingSlider;
	private float sliderX;
	private float sliderW;
	private @Nullable BindSetting listening;

	LiquidGlassSheet(Host host) {
		this.host = host;
	}

	void open(Module target) {
		boolean switching = module != null && module != target;
		module = target;
		if (!switching) {
			customX = Float.NaN;
			customY = Float.NaN;
		}
		draggingSheet = false;
		draggingSlider = null;
		listening = null;
		scroll = 0f;
		scrollTarget = 0f;
		headerToggleAnim.snapTo(target.isEnabled() ? 1.0 : 0.0);
		openAnim.snapTo(0);
		openAnim.animateTo(1);
	}

	void close() {
		module = null;
		draggingSheet = false;
		draggingSlider = null;
		listening = null;
		customX = Float.NaN;
		customY = Float.NaN;
		scroll = 0f;
		scrollTarget = 0f;
	}

	boolean isOpen() {
		return module != null;
	}

	@Nullable Module module() {
		return module;
	}

	boolean isClientSettings() {
		return module instanceof ClientSettings;
	}

	boolean isListening() {
		return listening != null;
	}

	boolean contains(float mx, float my) {
		if (module == null) {
			return false;
		}
		layout();
		return inside(mx, my, sx, sy, sw, sh);
	}

	/** Clamps a sheet coordinate inside the viewport with a consistent outer margin. */
	public static float clampCoord(float pos, float size, float viewSize) {
		float max = Math.max(MARGIN, viewSize - size - MARGIN);
		return Math.max(MARGIN, Math.min(max, pos));
	}

	/** Computes default {x, y} placement: cleanly to the right of the window, else left, else inside viewport. */
	public static float[] computeDefaultOrigin(float winX, float winY, float winW, float sheetW, float sheetH,
			float viewW, float viewH) {
		float rightX = winX + winW + GAP_FROM_WINDOW;
		float x;
		if (rightX + sheetW <= viewW - MARGIN) {
			x = rightX;
		} else {
			float leftX = winX - sheetW - GAP_FROM_WINDOW;
			if (leftX >= MARGIN) {
				x = leftX;
			} else {
				x = clampCoord(viewW - sheetW - MARGIN, sheetW, viewW);
			}
		}
		float y = clampCoord(winY, sheetH, viewH);
		return new float[]{x, y};
	}

	private float computeWidth() {
		if (isClientSettings()) {
			return CLIENT_W;
		}
		return MODULE_W;
	}

	private List<Row> buildRows(float contentW) {
		List<Row> out = new ArrayList<>();
		if (module == null) {
			return out;
		}
		if (module instanceof ClientSettings cs) {
			addRow(out, cs.liquidGlassGui, contentW);
			if (cs.liquidGlassHud.isVisible()) {
				addRow(out, cs.liquidGlassHud, contentW);
			}
			if (cs.glassOpacity.isVisible()) {
				addRow(out, cs.glassOpacity, contentW);
			}
			if (cs.glassBlur.isVisible()) {
				addRow(out, cs.glassBlur, contentW);
			}
			out.add(new Row(null, 14f, false));
			addRow(out, cs.uiScale, contentW);
			addRow(out, cs.accent, contentW);
			addRow(out, cs.clientColor, contentW);
			out.add(new Row(null, 14f, false));
			addRow(out, cs.menuBlur, contentW);
			addRow(out, cs.hudBlur, contentW);
			addRow(out, cs.panelOpacity, contentW);
			out.add(new Row(null, 14f, false));
			addRow(out, cs.toggleNotifications, contentW);
			addRow(out, cs.preferVulkan, contentW);
			return out;
		}
		boolean anyVisible = false;
		for (Setting<?> s : module.getSettings()) {
			if (s.isVisible()) {
				addRow(out, s, contentW);
				anyVisible = true;
			}
		}
		if (anyVisible) {
			out.add(new Row(null, 14f, false));
		}
		addRow(out, module.getBind(), contentW);
		return out;
	}

	private void addRow(List<Row> out, Setting<?> s, float contentW) {
		if (s instanceof ModeSetting m) {
			float labelW = Fonts.width(Lang.t(m.getName()), LABEL_SIZE, false);
			float pillW = modePillWidth(m, contentW);
			boolean stacked = labelW + pillW + 14f > contentW;
			out.add(new Row(m, stacked ? 64f : 40f, stacked));
			return;
		}
		float h = switch (s) {
			case BoolSetting ignored -> 38f;
			case NumberSetting ignored -> 52f;
			case ColorSetting ignored -> 40f;
			case BindSetting ignored -> 40f;
			default -> 38f;
		};
		out.add(new Row(s, h, false));
	}

	private float modePillWidth(ModeSetting m, float contentW) {
		float textW = Fonts.width(Lang.mode(m.get()), VALUE_SIZE, false);
		return Math.min(contentW, Math.max(82f, textW + 26f));
	}

	private void layout() {
		if (module == null) {
			return;
		}
		sw = computeWidth();
		float contentW = sw - PAD * 2f;
		List<Row> rows = buildRows(contentW);
		float contentH = 0f;
		for (Row r : rows) {
			contentH += r.height;
		}
		float maxH = Math.max(160f, Math.min(host.winH(), host.viewH() - MARGIN * 2f));
		sh = Math.min(maxH, HEADER_H + 10f + contentH + 12f);

		if (!Float.isNaN(customX) && !Float.isNaN(customY)) {
			customX = clampCoord(customX, sw, host.viewW());
			customY = clampCoord(customY, sh, host.viewH());
			sx = customX;
			sy = customY;
		} else {
			float[] origin = computeDefaultOrigin(host.winX(), host.winY(), host.winW(), sw, sh, host.viewW(), host.viewH());
			sx = origin[0];
			sy = origin[1];
		}
	}

	private float closeBtnX() {
		return sx + sw - PAD + 2f - CLOSE_BTN;
	}

	private float closeBtnY() {
		return sy + (HEADER_H - CLOSE_BTN) * 0.5f;
	}

	private float headerSwitchX() {
		return closeBtnX() - 10f - HEADER_SWITCH_W;
	}

	private float headerSwitchY() {
		return sy + (HEADER_H - HEADER_SWITCH_H) * 0.5f;
	}

	private float bodyY() {
		return sy + HEADER_H + 6f;
	}

	private float bodyH() {
		return Math.max(1f, sy + sh - 10f - bodyY());
	}

	private float maxScroll(List<Row> rows) {
		float total = 0f;
		for (Row r : rows) {
			total += r.height;
		}
		return Math.max(0f, total - bodyH());
	}

	void draw(GuiGraphicsExtractor g, float mx, float my, float parentAlpha) {
		if (module == null) {
			return;
		}
		layout();
		float t = openAnim.getFloat();
		float a = parentAlpha * t;
		if (a <= 0.005f) {
			return;
		}

		float contentW = sw - PAD * 2f;
		List<Row> rows = buildRows(contentW);
		float maxScr = maxScroll(rows);
		scrollTarget = Math.max(0f, Math.min(maxScr, scrollTarget));
		scroll += (scrollTarget - scroll) * 0.35f;
		scroll = Math.max(0f, Math.min(maxScr, scroll));

		float slideX = (1f - t) * 8f;
		g.pose().pushMatrix();
		g.pose().translate(slideX, 0f);

		// Floating Liquid Glass sheet shell
		LiquidGlass.shell(g, sx, sy, sw, sh, RADIUS, a);

		// Header: title, optional quick ON/OFF switch, minimal close button
		float titleRightLimit = isClientSettings() ? closeBtnX() - 10f : headerSwitchX() - 12f;
		String title = isClientSettings() ? Lang.t("Client Settings") : Lang.name(module);
		Fonts.draw(g, Fonts.trim(title, TITLE_SIZE, true, Math.max(40f, titleRightLimit - (sx + PAD))),
				sx + PAD, sy + (HEADER_H - TITLE_SIZE) * 0.5f - 0.8f, TITLE_SIZE,
				ColorUtil.multiplyAlpha(0xFFFFFFFF, a), true);

		if (!isClientSettings()) {
			headerToggleAnim.animateTo(module.isEnabled() ? 1.0 : 0.0);
			LiquidGlassScreen.drawGlassSwitch(g, headerSwitchX(), headerSwitchY(),
					HEADER_SWITCH_W, HEADER_SWITCH_H, headerToggleAnim.getFloat(), a);
		}

		float cbx = closeBtnX();
		float cby = closeBtnY();
		boolean closeHover = inside(mx - slideX, my, cbx, cby, CLOSE_BTN, CLOSE_BTN);
		float ch = hover("sheet-close", closeHover);
		if (ch > 0.02f) {
			Render2D.circle(g, cbx + CLOSE_BTN * 0.5f, cby + CLOSE_BTN * 0.5f, CLOSE_BTN * 0.5f,
					ColorUtil.multiplyAlpha(0x26FFFFFF, a * ch));
		}
		g.pose().pushMatrix();
		g.pose().translate(cbx + CLOSE_BTN * 0.5f, cby + CLOSE_BTN * 0.5f);
		g.pose().scale(0.76f, 0.76f);
		Icons.close(g, 0f, 0f, ColorUtil.multiplyAlpha(ColorUtil.lerp(0xB8FFFFFF, 0xFFFFFFFF, ch), a));
		g.pose().popMatrix();

		LiquidGlass.divider(g, sx + 14f, sy + HEADER_H, sw - 28f, a);

		// Scissored scrollable settings rows
		float by = bodyY();
		float bh = bodyH();
		g.enableScissor((int) Math.floor(sx + 2f), (int) Math.floor(by),
				(int) Math.ceil(sx + sw - 2f), (int) Math.ceil(by + bh));

		float y = by - scroll;
		float lx = sx + PAD;
		float amx = mx - slideX;
		for (Row r : rows) {
			if (y + r.height >= by - 2f && y <= by + bh + 2f) {
				if (r.setting == null) {
					LiquidGlass.divider(g, lx, y + r.height * 0.5f, contentW, a);
				} else {
					drawRow(g, r, lx, y, contentW, amx, my, a);
				}
			}
			y += r.height;
		}
		g.disableScissor();

		// Whisper-thin glass scrollbar when scrollable
		if (maxScr > 0.5f) {
			float totalH = maxScr + bh;
			float thumbH = Math.max(24f, bh * (bh / totalH));
			float thumbY = by + (bh - thumbH) * (scroll / maxScr);
			Render2D.rect(g, sx + sw - 6.5f, thumbY, 3f, thumbH, 1.5f, ColorUtil.multiplyAlpha(0x4AFFFFFF, a));
		}

		g.pose().popMatrix();
	}

	private void drawRow(GuiGraphicsExtractor g, Row row, float x, float y, float w, float mx, float my, float a) {
		Setting<?> st = row.setting;
		if (st == null) {
			return;
		}
		int textHi = ColorUtil.multiplyAlpha(0xF8FFFFFF, a);
		int textSoft = ColorUtil.multiplyAlpha(0xEEFFFFFF, a);

		switch (st) {
			case BoolSetting b -> {
				Animation anim = boolAnim(b);
				float on = anim.getFloat();
				boolean rowHover = inside(mx, my, x - 4f, y, w + 8f, row.height);
				float h = hover(b, rowHover);
				int labelCol = ColorUtil.lerp(0xDCFFFFFF, 0xFFFFFFFF, Math.max(on, h * 0.6f));
				Fonts.draw(g, Fonts.trim(Lang.t(b.getName()), LABEL_SIZE, false, w - ROW_SWITCH_W - 12f),
						x, y + (row.height - LABEL_SIZE) * 0.5f - 0.8f, LABEL_SIZE,
						ColorUtil.multiplyAlpha(labelCol, a), false);
				LiquidGlassScreen.drawGlassSwitch(g, x + w - ROW_SWITCH_W, y + (row.height - ROW_SWITCH_H) * 0.5f,
						ROW_SWITCH_W, ROW_SWITCH_H, on, a);
			}
			case NumberSetting n -> {
				String val = n.format();
				float valW = Fonts.width(val, VALUE_SIZE, false);
				Fonts.draw(g, Fonts.trim(Lang.t(n.getName()), LABEL_SIZE, false, Math.max(40f, w - valW - 10f)),
						x, y + 7f, LABEL_SIZE, textHi, false);
				Fonts.drawRight(g, val, x + w, y + 7.5f, VALUE_SIZE, ColorUtil.multiplyAlpha(0xE4FFFFFF, a), false);

				float trackY = y + 34f;
				float trackH = 4f;
				float progress = (float) n.getProgress();
				float fillW = Math.max(0f, Math.min(w, w * progress));

				// Recessed glass slider track (high legibility on both sunlit sky and dark foliage)
				Render2D.rect(g, x, trackY, w, trackH, 2f, ColorUtil.multiplyAlpha(0x52080E1A, a));
				Render2D.outline(g, x, trackY, w, trackH, 2f, 0.9f, ColorUtil.multiplyAlpha(0x36FFFFFF, a));
				if (fillW > 1f) {
					int accentFill = ColorUtil.withAlpha(ColorUtil.lerp(Theme.accent(), 0xFFFFFFFF, 0.24f), 0xEB);
					Render2D.rect(g, x, trackY, fillW, trackH, 2f, ColorUtil.multiplyAlpha(accentFill, a));
				}

				// Crisp floating white glass knob
				float kx = x + fillW;
				float ky = trackY + trackH * 0.5f;
				boolean active = draggingSlider == n || inside(mx, my, x - 6f, trackY - 8f, w + 12f, 20f);
				float knobR = active ? 7f : 6.2f;
				Render2D.shadow(g, kx - knobR, ky - knobR + 1f, knobR * 2f, knobR * 2f, knobR, 4.5f,
						ColorUtil.multiplyAlpha(0x3E000000, a));
				Render2D.circle(g, kx, ky, knobR, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
			}
			case ModeSetting m -> {
				String val = Lang.mode(m.get());
				float pillH = 26f;
				float pillW = row.stackedMode ? w : modePillWidth(m, w);
				float pillX = row.stackedMode ? x : x + w - pillW;
				float pillY = row.stackedMode ? y + 29f : y + (row.height - pillH) * 0.5f;

				float labelY = row.stackedMode ? y + 6f : y + (row.height - LABEL_SIZE) * 0.5f - 0.8f;
				float labelMaxW = row.stackedMode ? w : Math.max(40f, w - pillW - 10f);
				Fonts.draw(g, Fonts.trim(Lang.t(m.getName()), LABEL_SIZE, false, labelMaxW),
						x, labelY, LABEL_SIZE, textHi, false);

				boolean pillHover = inside(mx, my, pillX, pillY, pillW, pillH);
				float h = hover(m, pillHover);
				int fill = ColorUtil.lerp(0x28FFFFFF, 0x3EFFFFFF, h);
				int rim = ColorUtil.lerp(0x34FFFFFF, 0x56FFFFFF, h);
				Render2D.rect(g, pillX, pillY, pillW, pillH, pillH * 0.5f, ColorUtil.multiplyAlpha(fill, a));
				Render2D.outline(g, pillX, pillY, pillW, pillH, pillH * 0.5f, 1f, ColorUtil.multiplyAlpha(rim, a));
				Fonts.drawCentered(g, Fonts.trim(val, VALUE_SIZE, false, pillW - 18f),
						pillX + pillW * 0.5f, pillY + (pillH - VALUE_SIZE) * 0.5f - 0.8f, VALUE_SIZE,
						ColorUtil.multiplyAlpha(0xFFFFFFFF, a), false);
			}
			case ColorSetting c -> {
				Fonts.draw(g, Lang.t(c.getName()), x, y + (row.height - LABEL_SIZE) * 0.5f - 0.8f, LABEL_SIZE, textHi, false);
				float cy = y + row.height * 0.5f;
				if (module instanceof ClientSettings cs && c == cs.accent) {
					int[] presets = ClientSettings.ACCENT_PRESETS;
					float step = 24f;
					float startX = x + w - 7f - (presets.length - 1) * step;
					for (int i = 0; i < presets.length; i++) {
						float cx = startX + i * step;
						int preset = presets[i];
						boolean sel = (preset & 0xFFFFFF) == (c.argb() & 0xFFFFFF);
						if (sel) {
							Render2D.outline(g, cx - 9f, cy - 9f, 18f, 18f, 9f, 1.6f, ColorUtil.multiplyAlpha(0xFFFFFFFF, a));
						}
						Render2D.shadow(g, cx - 6f, cy - 5.5f, 12f, 12f, 6f, 3f, ColorUtil.multiplyAlpha(0x30000000, a));
						Render2D.circle(g, cx, cy, 6f, ColorUtil.multiplyAlpha(preset | 0xFF000000, a));
					}
				} else {
					float swR = 10f;
					float cx = x + w - swR;
					Render2D.shadow(g, cx - swR, cy - swR + 1f, swR * 2f, swR * 2f, swR, 4f,
							ColorUtil.multiplyAlpha(0x34000000, a));
					Render2D.circle(g, cx, cy, swR, ColorUtil.multiplyAlpha(c.argb() | 0xFF000000, a));
					Render2D.outline(g, cx - swR, cy - swR, swR * 2f, swR * 2f, swR, 1.3f,
							ColorUtil.multiplyAlpha(0x70FFFFFF, a));
				}
			}
			case BindSetting b -> {
				Fonts.draw(g, Lang.t(b.getName()), x, y + (row.height - LABEL_SIZE) * 0.5f - 0.8f, LABEL_SIZE, textSoft, false);
				boolean active = listening == b;
				String keyText = active ? Lang.t("Press key...") : Hotkeys.keyName(b.key());
				float badgeH = 24f;
				float badgeW = Math.max(46f, Fonts.width(keyText, 12f, false) + 18f);
				float bx = x + w - badgeW;
				float by = y + (row.height - badgeH) * 0.5f;
				boolean bh = inside(mx, my, bx, by, badgeW, badgeH);
				int fill = active
						? ColorUtil.withAlpha(Theme.accent(), 0x88)
						: (bh ? 0x3CFFFFFF : 0x26FFFFFF);
				int rim = active ? 0x70FFFFFF : (bh ? 0x52FFFFFF : 0x34FFFFFF);
				Render2D.rect(g, bx, by, badgeW, badgeH, 7f, ColorUtil.multiplyAlpha(fill, a));
				Render2D.outline(g, bx, by, badgeW, badgeH, 7f, 1f, ColorUtil.multiplyAlpha(rim, a));
				Fonts.drawCentered(g, keyText, bx + badgeW * 0.5f, by + (badgeH - 12f) * 0.5f - 0.8f, 12f,
						ColorUtil.multiplyAlpha(0xFFFFFFFF, a), false);
			}
			default -> {
			}
		}
	}

	private Animation boolAnim(BoolSetting b) {
		Animation an = boolAnims.computeIfAbsent(b, k -> new Animation(b.isEnabled() ? 1 : 0, 140, Easing.OUT_CUBIC));
		an.animateTo(b.isEnabled() ? 1 : 0);
		return an;
	}

	private float hover(Object key, boolean hovered) {
		Animation an = hoverAnims.computeIfAbsent(key, k -> new Animation(0, 90, Easing.OUT_QUAD));
		an.animateTo(hovered ? 1 : 0);
		return an.getFloat();
	}

	private void startSheetDrag(float mx, float my) {
		draggingSheet = true;
		customX = sx;
		customY = sy;
		dragOffX = mx - sx;
		dragOffY = my - sy;
	}

	boolean mouseClicked(float mx, float my, int button) {
		if (module == null) {
			return false;
		}
		layout();
		if (!inside(mx, my, sx, sy, sw, sh)) {
			return false;
		}
		boolean left = LiquidGlassScreen.isLeftClick(button);
		boolean right = LiquidGlassScreen.isRightClick(button);

		// Header controls & header drag
		if (my <= sy + HEADER_H) {
			if (left && inside(mx, my, closeBtnX() - 2f, closeBtnY() - 2f, CLOSE_BTN + 4f, CLOSE_BTN + 4f)) {
				close();
				return true;
			}
			if (left && !isClientSettings()
					&& inside(mx, my, headerSwitchX() - 2f, headerSwitchY() - 2f, HEADER_SWITCH_W + 4f, HEADER_SWITCH_H + 4f)) {
				module.toggle();
				return true;
			}
			if (left) {
				startSheetDrag(mx, my);
			}
			return true;
		}

		// Row hit testing
		float by = bodyY();
		float bh = bodyH();
		if (my < by || my > by + bh) {
			return true;
		}
		float contentW = sw - PAD * 2f;
		float lx = sx + PAD;
		float y = by - scroll;
		for (Row r : buildRows(contentW)) {
			if (my >= y && my < y + r.height) {
				if (r.setting == null) {
					return true;
				}
				handleRowClick(r, lx, y, contentW, mx, my, left, right);
				return true;
			}
			y += r.height;
		}
		return true;
	}

	private void handleRowClick(Row row, float x, float y, float w, float mx, float my, boolean left, boolean right) {
		switch (row.setting) {
			case BoolSetting b -> {
				if (left) {
					b.toggle();
				}
			}
			case NumberSetting n -> {
				if (left) {
					draggingSlider = n;
					sliderX = x;
					sliderW = w;
					n.setProgress((mx - x) / w);
				} else if (right) {
					n.reset();
				}
			}
			case ModeSetting m -> {
				if (left || right) {
					m.cycle(left);
				}
			}
			case ColorSetting c -> {
				if (module instanceof ClientSettings cs && c == cs.accent) {
					if (!left) {
						return;
					}
					int[] presets = ClientSettings.ACCENT_PRESETS;
					float step = 24f;
					float startX = x + w - 7f - (presets.length - 1) * step;
					float cy = y + row.height * 0.5f;
					for (int i = 0; i < presets.length; i++) {
						float cx = startX + i * step;
						if (inside(mx, my, cx - 10f, cy - 10f, 20f, 20f)) {
							c.set(presets[i]);
							return;
						}
					}
				} else if (left) {
					c.set(nextPresetColor(c.argb()));
				} else if (right) {
					c.reset();
				}
			}
			case BindSetting b -> {
				if (left) {
					listening = listening == b ? null : b;
				} else if (right) {
					b.set(BindSetting.NONE);
					if (listening == b) {
						listening = null;
					}
				}
			}
			default -> {
			}
		}
	}

	public static int nextPresetColor(int currentArgb) {
		int curRgb = currentArgb & 0xFFFFFF;
		for (int i = 0; i < COLOR_CYCLE.length; i++) {
			if ((COLOR_CYCLE[i] & 0xFFFFFF) == curRgb) {
				return COLOR_CYCLE[(i + 1) % COLOR_CYCLE.length];
			}
		}
		return COLOR_CYCLE[0];
	}

	boolean mouseDragged(float mx, float my) {
		if (draggingSheet) {
			customX = clampCoord(mx - dragOffX, sw, host.viewW());
			customY = clampCoord(my - dragOffY, sh, host.viewH());
			sx = customX;
			sy = customY;
			return true;
		}
		if (draggingSlider != null) {
			draggingSlider.setProgress((mx - sliderX) / sliderW);
			return true;
		}
		return false;
	}

	void mouseReleased() {
		draggingSheet = false;
		draggingSlider = null;
	}

	void scroll(double amount) {
		if (module == null) {
			return;
		}
		layout();
		float maxScr = maxScroll(buildRows(sw - PAD * 2f));
		scrollTarget = Math.max(0f, Math.min(maxScr, scrollTarget - (float) amount * 32f));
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

	/** Sheet geometry {x, y, w, h, dragX, dragY} in layout units for GameTests. */
	float[] boundsLayout() {
		layout();
		float dragX = sx + sw * 0.35f;
		float dragY = sy + HEADER_H * 0.5f;
		return new float[]{sx, sy, sw, sh, dragX, dragY};
	}

	/** Visible setting row bounds {x, y, w, h} in layout units, or null if absent. */
	float @Nullable [] rowBoundsLayout(String settingName) {
		if (module == null) {
			return null;
		}
		layout();
		float contentW = sw - PAD * 2f;
		float y = bodyY() - scroll;
		for (Row r : buildRows(contentW)) {
			if (r.setting != null && r.setting.getName().equalsIgnoreCase(settingName)) {
				return new float[]{sx + PAD, y, contentW, r.height};
			}
			y += r.height;
		}
		return null;
	}

	private static boolean inside(float mx, float my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
