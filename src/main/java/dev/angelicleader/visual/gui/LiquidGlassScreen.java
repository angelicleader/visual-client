package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.LiquidGlass;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.render.Ui;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ultra213 Liquid Glass ClickGUI: restrained Apple / iOS 26 inspired refractive frosted glass floating
 * directly over the live crisp 3D Minecraft world (no dark backdrop or fullscreen blur).
 */
public class LiquidGlassScreen extends Screen implements LiquidGlassSheet.Host {
	public static final float W = 900f;
	public static final float H = 560f;
	public static final float RADIUS = 22f;

	private static final float TOP_H = 62f;
	private static final float FOOTER_H = 38f;
	private static final float PAD_X = 24f;
	private static final float GRID_TOP_PAD = 12f;
	private static final float GRID_BOTTOM_PAD = 12f;
	private static final float GUTTER = 14f;
	private static final float CARD_H = 54f;
	private static final float ROW_GAP = 10f;
	private static final float CARD_RADIUS = 14f;

	private static final float TOGGLE_W = 38f;
	private static final float TOGGLE_H = 22f;
	private static final float SEG_W = 86f;
	private static final float SEG_PAD = 3f;
	private static final float SEG_H = 34f;
	private static final float SEARCH_W = 172f;
	private static final float SEARCH_H = 32f;
	private static final float ICON_BTN = 32f;
	private static final float SAVE_W = 64f;
	private static final float SAVE_H = 24f;
	private static final float REFERENCE_UI_SCALE = 1.2f;

	private static float winX = Float.NaN;
	private static float winY = Float.NaN;
	private static Category tab = Category.VISUALS;
	private static final Map<Category, Float> scrollByTab = new HashMap<>();

	private final Animation open = new Animation(0, 180, Easing.OUT_CUBIC);
	private final Animation tabSlide = new Animation(tab.ordinal(), 180, Easing.OUT_CUBIC);
	private final Map<Module, Animation> toggleAnims = new HashMap<>();
	private final Map<Object, Animation> hoverAnims = new HashMap<>();
	private final LiquidGlassSheet sheet = new LiquidGlassSheet(this);

	private String search = "";
	private boolean searchFocused;
	private boolean draggingWindow;
	private float dragDX;
	private float dragDY;
	private float scroll;
	private float scrollTarget;
	private boolean closing;
	private boolean closeRequested;

	public LiquidGlassScreen() {
		super(Component.literal("Visual Liquid Glass"));
	}

	/** Computes GUI units per layout unit so the window scales cleanly across resolutions and GUI scales. */
	public static float computeScale(int guiScaledWidth, int guiScaledHeight, float uiPx, float uiScale) {
		float base = uiPx * uiScale / REFERENCE_UI_SCALE;
		if (base <= 0.001f) {
			return 1f;
		}
		float vw = guiScaledWidth / base;
		float vh = guiScaledHeight / base;
		float fit = Math.min(1f, Math.min((vw - 48f) / W, (vh - 48f) / H));
		return base * Math.max(0.3f, fit);
	}

	static float scale() {
		Minecraft mc = Minecraft.getInstance();
		return computeScale(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(),
				Ui.px(), Theme.uiScale());
	}

	public static float clampWindowX(float x, float viewW) {
		float minX = -W + 100f;
		float maxX = Math.max(minX, viewW - 100f);
		return Math.max(minX, Math.min(maxX, x));
	}

	public static float clampWindowY(float y, float viewH) {
		float maxY = Math.max(8f, viewH - 64f);
		return Math.max(8f, Math.min(maxY, y));
	}

	public static boolean isLeftClick(int button) {
		return button == InputConstants.MOUSE_BUTTON_LEFT;
	}

	public static boolean isRightClick(int button) {
		return button == InputConstants.MOUSE_BUTTON_RIGHT;
	}

	/** Pure filter/sort helper (excludes {@link ClientSettings}, filters by tab or cross-category search). */
	public static List<Module> filterModules(List<Module> allModules, Category activeTab, @Nullable String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module m : allModules) {
			if (m instanceof ClientSettings) {
				continue;
			}
			if (q.isEmpty()) {
				if (m.getCategory() == activeTab) {
					out.add(m);
				}
			} else if (m.matches(q)) {
				out.add(m);
			}
		}
		out.sort(Comparator.comparing(m -> Lang.name(m).toLowerCase(Locale.ROOT)));
		return out;
	}

	public static int countActiveModules(List<Module> allModules) {
		int count = 0;
		for (Module m : allModules) {
			if (!(m instanceof ClientSettings) && m.isEnabled()) {
				count++;
			}
		}
		return count;
	}

	@Override
	protected void init() {
		float s = scale();
		float vw = width / s;
		float vh = height / s;
		if (Float.isNaN(winX) || Float.isNaN(winY)) {
			winX = (vw - W) * 0.5f;
			winY = Math.max(16f, (vh - H) * 0.5f);
		} else {
			winX = clampWindowX(winX, vw);
			winY = clampWindowY(winY, vh);
		}
		open.snapTo(0);
		open.animateTo(1);
		tabSlide.snapTo(tab.ordinal());
		scroll = scrollTarget = scrollByTab.getOrDefault(tab, 0f);
	}

	private float vx(double mouseX) {
		return (float) (mouseX / scale());
	}

	private float vy(double mouseY) {
		return (float) (mouseY / scale());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		// True transparency over the live razor-sharp 3D world: NEVER blur fullscreen and NEVER paint a dark backdrop.
		float t = open.getFloat();
		g.fill(0, 0, width, height, ColorUtil.multiplyAlpha(0x14080A12, t));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		float s = scale();
		float mx = vx(mouseX);
		float my = vy(mouseY);
		float a = open.getFloat();

		if (closing && open.isDone()) {
			if (!closeRequested) {
				closeRequested = true;
				minecraft.execute(() -> {
					if (minecraft.gui.screen() == this) {
						minecraft.gui.setScreen(null);
					}
				});
			}
			return;
		}

		scroll += (scrollTarget - scroll) * 0.32f;
		tabSlide.animateTo(tab.ordinal());

		g.pose().pushMatrix();
		g.pose().scale(s, s);

		// Subtle 180ms OUT_CUBIC open/close scale & gentle vertical float
		float cx = winX + W * 0.5f;
		float cy = winY + H * 0.5f;
		float pop = 0.97f + 0.03f * a;
		g.pose().translate(cx, cy + (1f - a) * 8f);
		g.pose().scale(pop, pop);
		g.pose().translate(-cx, -cy);

		drawWindow(g, mx, my, a);
		if (sheet.isOpen()) {
			sheet.draw(g, mx, my, a);
		}
		g.pose().popMatrix();
	}

	// ---- layout geometry shared by draw and input ----

	private float segTrackW() {
		return Category.values().length * SEG_W + SEG_PAD * 2f;
	}

	private float segTrackX() {
		return winX + (W - segTrackW()) * 0.5f;
	}

	private float segTrackY() {
		return winY + (TOP_H - SEG_H) * 0.5f;
	}

	private float gearBtnX() {
		return winX + W - 22f - ICON_BTN;
	}

	private float hudBtnX() {
		return gearBtnX() - 8f - ICON_BTN;
	}

	private float topBtnY() {
		return winY + (TOP_H - ICON_BTN) * 0.5f;
	}

	private float searchX() {
		return hudBtnX() - 10f - SEARCH_W;
	}

	private float searchY() {
		return winY + (TOP_H - SEARCH_H) * 0.5f;
	}

	private float bodyY() {
		return winY + TOP_H;
	}

	private float bodyH() {
		return H - TOP_H - FOOTER_H;
	}

	private float colW() {
		return (W - PAD_X * 2f - GUTTER) * 0.5f;
	}

	private float cardX(int index) {
		return winX + PAD_X + (index % 2) * (colW() + GUTTER);
	}

	private float cardY(int index) {
		return bodyY() + GRID_TOP_PAD + (index / 2) * (CARD_H + ROW_GAP) - scroll;
	}

	private float cardToggleX(float cardX) {
		return cardX + colW() - 16f - TOGGLE_W;
	}

	private float cardDotsCX(float cardX) {
		return cardToggleX(cardX) - 24f;
	}

	private float footerY() {
		return winY + H - FOOTER_H;
	}

	private float saveBtnX() {
		return winX + W - 24f - SAVE_W;
	}

	private float saveBtnY() {
		return footerY() + (FOOTER_H - SAVE_H) * 0.5f;
	}

	private float maxScroll(int count) {
		int rows = (count + 1) / 2;
		if (rows == 0) {
			return 0f;
		}
		float contentH = GRID_TOP_PAD + rows * (CARD_H + ROW_GAP) - ROW_GAP + GRID_BOTTOM_PAD;
		return Math.max(0f, contentH - bodyH());
	}

	// ---- drawing ----

	private void drawWindow(GuiGraphicsExtractor g, float mx, float my, float a) {
		// Main floating Liquid Glass shell
		LiquidGlass.shell(g, winX, winY, W, H, RADIUS, a);

		boolean sheetBlocking = sheet.isOpen() && sheet.contains(mx, my);
		drawTopBar(g, mx, my, a, sheetBlocking);
		LiquidGlass.divider(g, winX + 18f, winY + TOP_H, W - 36f, a);

		drawModuleGrid(g, mx, my, a, sheetBlocking);

		LiquidGlass.divider(g, winX + 18f, footerY(), W - 36f, a);
		drawFooter(g, mx, my, a, sheetBlocking);
	}

	private void drawTopBar(GuiGraphicsExtractor g, float mx, float my, float a, boolean blocked) {
		float cy = winY + TOP_H * 0.5f;

		// Left: crisp minimal title + quiet active module count
		float titleX = winX + 26f;
		String title = VisualClient.NAME;
		Fonts.draw(g, title, titleX, cy - 9.2f, 17f, ColorUtil.multiplyAlpha(0xFFFFFFFF, a), true);
		int activeCount = countActiveModules(VisualClient.get().modules().getModules());
		float countX = titleX + Fonts.width(title, 17f, true) + 10f;
		Fonts.draw(g, activeCount + " on", countX, cy - 4.5f, 12f, ColorUtil.multiplyAlpha(0xB8FFFFFF, a), false);

		// Center: Liquid Glass Segmented Control with animated sliding specular glass pill
		float stx = segTrackX();
		float sty = segTrackY();
		float stw = segTrackW();
		Render2D.rect(g, stx, sty, stw, SEG_H, SEG_H * 0.5f, ColorUtil.multiplyAlpha(0x32060A14, a));
		Render2D.outline(g, stx, sty, stw, SEG_H, SEG_H * 0.5f, 1f, ColorUtil.multiplyAlpha(0x1EFFFFFF, a));

		float pillX = stx + SEG_PAD + tabSlide.getFloat() * SEG_W;
		float pillH = SEG_H - SEG_PAD * 2f;
		float pillAlpha = search.isEmpty() ? a : a * 0.35f;
		int pillTint = ColorUtil.lerp(0xFF42506A, Theme.accent(), 0.22f);
		LiquidGlass.pill(g, pillX, sty + SEG_PAD, SEG_W, pillH, pillH * 0.5f, pillTint, pillAlpha);

		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			Category c = cats[i];
			float segX = stx + SEG_PAD + i * SEG_W;
			boolean active = c == tab && search.isEmpty();
			boolean hovered = !blocked && inside(mx, my, segX, sty, SEG_W, SEG_H);
			float h = hover(c, hovered);
			int labelCol = active ? 0xFFFFFFFF : ColorUtil.lerp(0xC4FFFFFF, 0xEEFFFFFF, h);
			Fonts.drawCentered(g, Lang.tab(c), segX + SEG_W * 0.5f, cy - 7.5f, 13.5f,
					ColorUtil.multiplyAlpha(labelCol, a), false);
		}

		// Right: translucent glass Search pill + HUD Editor + Client Settings circular glass buttons
		float srx = searchX();
		float sry = searchY();
		boolean searchHover = !blocked && inside(mx, my, srx, sry, SEARCH_W, SEARCH_H);
		float sh = hover("search-pill", searchHover || searchFocused);
		Render2D.rect(g, srx, sry, SEARCH_W, SEARCH_H, SEARCH_H * 0.5f,
				ColorUtil.multiplyAlpha(ColorUtil.lerp(0x2E060A14, 0x42080D1A, sh), a));
		Render2D.outline(g, srx, sry, SEARCH_W, SEARCH_H, SEARCH_H * 0.5f, 1f,
				ColorUtil.multiplyAlpha(searchFocused ? 0x54FFFFFF : ColorUtil.lerp(0x1EFFFFFF, 0x34FFFFFF, sh), a));

		g.pose().pushMatrix();
		g.pose().translate(srx + 15f, sry + SEARCH_H * 0.5f);
		g.pose().scale(0.74f, 0.74f);
		Icons.search(g, 0f, 0f, ColorUtil.multiplyAlpha(searchFocused ? 0xE8FFFFFF : 0x9CFFFFFF, a));
		g.pose().popMatrix();

		boolean hasQuery = !search.isEmpty();
		float textMaxW = SEARCH_W - (hasQuery ? 48f : 34f);
		String shown = hasQuery ? search : Lang.t("Search");
		if (searchFocused && (System.currentTimeMillis() / 520L) % 2L == 0L) {
			shown = search + "|";
		}
		int textColor = (!hasQuery && !searchFocused) ? 0x9CFFFFFF : 0xFFFFFFFF;
		Fonts.draw(g, Fonts.trim(shown, 12.5f, false, textMaxW), srx + 27f, sry + (SEARCH_H - 12.5f) * 0.5f - 0.8f,
				12.5f, ColorUtil.multiplyAlpha(textColor, a), false);

		if (hasQuery) {
			float clx = srx + SEARCH_W - 14f;
			float cly = sry + SEARCH_H * 0.5f;
			boolean clearHover = !blocked && inside(mx, my, clx - 9f, cly - 9f, 18f, 18f);
			if (clearHover) {
				Render2D.circle(g, clx, cly, 8f, ColorUtil.multiplyAlpha(0x26FFFFFF, a));
			}
			g.pose().pushMatrix();
			g.pose().translate(clx, cly);
			g.pose().scale(0.62f, 0.62f);
			Icons.close(g, 0f, 0f, ColorUtil.multiplyAlpha(clearHover ? 0xFFFFFFFF : 0xB8FFFFFF, a));
			g.pose().popMatrix();
		}

		// HUD Editor circular glass button
		float hbx = hudBtnX();
		float tby = topBtnY();
		boolean hudHover = !blocked && inside(mx, my, hbx, tby, ICON_BTN, ICON_BTN);
		drawCircleGlassButton(g, hbx, tby, hudHover, false, a, "btn-hud");
		g.pose().pushMatrix();
		g.pose().translate(hbx + ICON_BTN * 0.5f, tby + ICON_BTN * 0.5f);
		g.pose().scale(0.84f, 0.84f);
		Icons.map(g, 0f, 0f, ColorUtil.multiplyAlpha(hudHover ? 0xFFFFFFFF : 0xD4FFFFFF, a));
		g.pose().popMatrix();

		// Client Settings circular glass button
		float gbx = gearBtnX();
		boolean gearActive = sheet.isClientSettings();
		boolean gearHover = !blocked && inside(mx, my, gbx, tby, ICON_BTN, ICON_BTN);
		drawCircleGlassButton(g, gbx, tby, gearHover, gearActive, a, "btn-gear");
		g.pose().pushMatrix();
		g.pose().translate(gbx + ICON_BTN * 0.5f, tby + ICON_BTN * 0.5f);
		g.pose().scale(0.82f, 0.82f);
		Icons.gear(g, 0f, 0f,
				ColorUtil.multiplyAlpha(gearHover || gearActive ? 0xFFFFFFFF : 0xDCFFFFFF, a),
				ColorUtil.multiplyAlpha(gearActive ? 0xD8313F58 : 0xC8253044, a));
		g.pose().popMatrix();
	}

	private void drawCircleGlassButton(GuiGraphicsExtractor g, float x, float y, boolean hovered,
			boolean active, float a, String animKey) {
		float h = hover(animKey, hovered || active);
		float r = ICON_BTN * 0.5f;
		if (active || h > 0.08f) {
			int tint = active ? ColorUtil.lerp(0xFF3E4D68, Theme.accent(), 0.25f) : 0xFF34415A;
			LiquidGlass.pill(g, x, y, ICON_BTN, ICON_BTN, r, tint, a * (active ? 0.94f : (0.55f + 0.35f * h)));
		} else {
			Render2D.rect(g, x, y, ICON_BTN, ICON_BTN, r, ColorUtil.multiplyAlpha(0x2E060A14, a));
			Render2D.outline(g, x, y, ICON_BTN, ICON_BTN, r, 1f, ColorUtil.multiplyAlpha(0x20FFFFFF, a));
		}
	}

	private void drawModuleGrid(GuiGraphicsExtractor g, float mx, float my, float a, boolean blocked) {
		List<Module> mods = visibleModules();
		float by = bodyY();
		float bh = bodyH();
		float maxScr = maxScroll(mods.size());
		scrollTarget = Math.max(0f, Math.min(maxScr, scrollTarget));
		scroll = Math.max(0f, Math.min(maxScr, scroll));

		g.enableScissor((int) Math.floor(winX + 4f), (int) Math.floor(by),
				(int) Math.ceil(winX + W - 4f), (int) Math.ceil(by + bh));

		float cw = colW();
		for (int i = 0; i < mods.size(); i++) {
			float cx = cardX(i);
			float cy = cardY(i);
			if (cy + CARD_H < by - 2f || cy > by + bh + 2f) {
				continue;
			}
			boolean cardHover = !blocked && my >= by && my <= by + bh && inside(mx, my, cx, cy, cw, CARD_H);
			drawModuleCard(g, mods.get(i), cx, cy, cw, mx, my, cardHover, a);
		}

		if (mods.isEmpty()) {
			Fonts.drawCentered(g, Lang.t("No matching modules"), winX + W * 0.5f, by + bh * 0.42f, 14.5f,
					ColorUtil.multiplyAlpha(0x8EFFFFFF, a), false);
		}
		g.disableScissor();

		// Subtle thin glass scrollbar indicator on the right edge when scrollable
		if (maxScr > 0.5f) {
			float totalH = maxScr + bh;
			float thumbH = Math.max(28f, (bh - 16f) * (bh / totalH));
			float trackTop = by + 8f;
			float trackTravel = (bh - 16f) - thumbH;
			float thumbY = trackTop + trackTravel * (scroll / maxScr);
			boolean scrollHover = !blocked && inside(mx, my, winX + W - 16f, by, 16f, bh);
			Render2D.rect(g, winX + W - 9.5f, thumbY, 3.5f, thumbH, 1.75f,
					ColorUtil.multiplyAlpha(scrollHover ? 0x72FFFFFF : 0x42FFFFFF, a));
		}
	}

	private void drawModuleCard(GuiGraphicsExtractor g, Module m, float x, float y, float w,
			float mx, float my, boolean cardHover, float a) {
		float h = hover(m, cardHover);
		float on = toggleAnim(m).getFloat();

		LiquidGlass.card(g, x, y, w, CARD_H, CARD_RADIUS, m.isEnabled(), h, a);

		// Crisp high-contrast module title (pure white when ON, clean frosted white when OFF)
		int nameCol = ColorUtil.lerp(0xDCFFFFFF, 0xFFFFFFFF, Math.max(on, h * 0.65f));
		Fonts.draw(g, Fonts.trim(Lang.name(m), 15f, false, w - 116f),
				x + 18f, y + (CARD_H - 15f) * 0.5f - 0.8f, 15f,
				ColorUtil.multiplyAlpha(nameCol, a), false);

		// Minimal "..." settings button
		float dcx = cardDotsCX(x);
		float midY = y + CARD_H * 0.5f;
		boolean sheetActive = sheet.isOpen() && sheet.module() == m;
		boolean dotsHover = cardHover && inside(mx, my, dcx - 15f, y, 30f, CARD_H);
		if (dotsHover || sheetActive) {
			Render2D.circle(g, dcx, midY, 12f, ColorUtil.multiplyAlpha(sheetActive ? 0x2AFFFFFF : 0x1EFFFFFF, a));
		}
		int dotsCol = (dotsHover || sheetActive)
				? 0xFFFFFFFF
				: ColorUtil.lerp(0x7CFFFFFF, 0xBAFFFFFF, h);
		Icons.dots(g, dcx, midY, ColorUtil.multiplyAlpha(dotsCol, a));

		// iOS-style translucent glass capsule switch
		float tx = cardToggleX(x);
		float ty = y + (CARD_H - TOGGLE_H) * 0.5f;
		drawGlassSwitch(g, tx, ty, TOGGLE_W, TOGGLE_H, on, a);
	}

	/** Shared minimalist iOS-style translucent glass capsule toggle switch. */
	static void drawGlassSwitch(GuiGraphicsExtractor g, float x, float y, float w, float h,
			float progress, float alpha) {
		float r = h * 0.5f;
		int trackOff = 0x48080D18;
		int trackOn = ColorUtil.withAlpha(ColorUtil.lerp(Theme.accent(), 0xFFFFFFFF, 0.16f), 0xD2);
		int trackFill = ColorUtil.lerp(trackOff, trackOn, progress);
		Render2D.rect(g, x, y, w, h, r, ColorUtil.multiplyAlpha(trackFill, alpha));

		int trackRim = ColorUtil.lerp(0x2AFFFFFF, 0x4EFFFFFF, progress);
		Render2D.outline(g, x, y, w, h, r, 1f, ColorUtil.multiplyAlpha(trackRim, alpha));

		float inset = 2.5f;
		float knobR = (h - inset * 2f) * 0.5f;
		float kx = x + inset + knobR + (w - inset * 2f - knobR * 2f) * progress;
		float ky = y + r;
		Render2D.shadow(g, kx - knobR, ky - knobR + 0.8f, knobR * 2f, knobR * 2f, knobR, 4f,
				ColorUtil.multiplyAlpha(0x36000000, alpha));
		Render2D.circle(g, kx, ky, knobR,
				ColorUtil.multiplyAlpha(ColorUtil.lerp(0xEAFFFFFF, 0xFFFFFFFF, progress), alpha));
	}

	private void drawFooter(GuiGraphicsExtractor g, float mx, float my, float a, boolean blocked) {
		float fy = footerY();
		Fonts.draw(g, Lang.t("LMB toggle  \u00B7  RMB settings  \u00B7  Drag header"),
				winX + 26f, fy + (FOOTER_H - 11.5f) * 0.5f - 0.6f, 11.5f,
				ColorUtil.multiplyAlpha(0xAEFFFFFF, a), false);

		float sbx = saveBtnX();
		float sby = saveBtnY();
		boolean saveHover = !blocked && inside(mx, my, sbx, sby, SAVE_W, SAVE_H);
		float sh = hover("btn-save", saveHover);
		int pillTint = ColorUtil.lerp(0xFF232C3F, 0xFF3B4A66, sh);
		LiquidGlass.pill(g, sbx, sby, SAVE_W, SAVE_H, SAVE_H * 0.5f, pillTint, a * (0.76f + 0.22f * sh));
		Fonts.drawCentered(g, Lang.t("Save"), sbx + SAVE_W * 0.5f, sby + (SAVE_H - 12f) * 0.5f - 0.8f, 12f,
				ColorUtil.multiplyAlpha(ColorUtil.lerp(0xE8FFFFFF, 0xFFFFFFFF, sh), a), false);
	}

	List<Module> visibleModules() {
		return filterModules(VisualClient.get().modules().getModules(), tab, search);
	}

	private Animation toggleAnim(Module m) {
		Animation an = toggleAnims.computeIfAbsent(m, k -> new Animation(m.isEnabled() ? 1 : 0, 150, Easing.OUT_CUBIC));
		an.animateTo(m.isEnabled() ? 1 : 0);
		return an;
	}

	private float hover(Object key, boolean hovered) {
		Animation an = hoverAnims.computeIfAbsent(key, k -> new Animation(0, 90, Easing.OUT_QUAD));
		an.animateTo(hovered ? 1 : 0);
		return an.getFloat();
	}

	private static boolean inside(float mx, float my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	// ---- input (MC 26.3 SDL3 InputConstants mouse buttons) ----

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (closing) {
			return true;
		}
		float mx = vx(event.x());
		float my = vy(event.y());
		int button = event.button();
		boolean left = isLeftClick(button);
		boolean right = isRightClick(button);

		// Floating settings sheet gets click priority when clicked inside
		if (sheet.isOpen() && sheet.mouseClicked(mx, my, button)) {
			searchFocused = false;
			return true;
		}

		// Clicking outside both the main window and the settings sheet closes the sheet (and blurs search)
		if (!inside(mx, my, winX, winY, W, H)) {
			searchFocused = false;
			if (sheet.isOpen()) {
				sheet.close();
			}
			return true;
		}

		// Search pill
		float srx = searchX();
		float sry = searchY();
		if (left && inside(mx, my, srx, sry, SEARCH_W, SEARCH_H)) {
			if (!search.isEmpty() && inside(mx, my, srx + SEARCH_W - 23f, sry, 23f, SEARCH_H)) {
				search = "";
				scroll = scrollTarget = scrollByTab.getOrDefault(tab, 0f);
			}
			searchFocused = true;
			return true;
		}
		searchFocused = false;

		if (left) {
			// Segmented category tabs
			float stx = segTrackX();
			float sty = segTrackY();
			Category[] cats = Category.values();
			for (int i = 0; i < cats.length; i++) {
				float segX = stx + SEG_PAD + i * SEG_W;
				if (inside(mx, my, segX, sty, SEG_W, SEG_H)) {
					openTab(cats[i]);
					return true;
				}
			}

			// HUD Editor circular button
			if (inside(mx, my, hudBtnX(), topBtnY(), ICON_BTN, ICON_BTN)) {
				minecraft.gui.setScreen(new HudEditorScreen(this));
				return true;
			}

			// Client Settings circular button
			if (inside(mx, my, gearBtnX(), topBtnY(), ICON_BTN, ICON_BTN)) {
				if (sheet.isClientSettings()) {
					sheet.close();
				} else {
					sheet.open(VisualClient.get().modules().get(ClientSettings.class));
				}
				return true;
			}

			// Save button in footer
			if (inside(mx, my, saveBtnX(), saveBtnY(), SAVE_W, SAVE_H)) {
				VisualClient.get().saveConfig();
				VisualClient.get().notifications().push(
						Lang.t("Config"), Lang.t("Saved"), Notification.Type.SUCCESS, 2400);
				return true;
			}
		}

		// Module cards
		float by = bodyY();
		float bh = bodyH();
		if (my >= by && my <= by + bh) {
			List<Module> mods = visibleModules();
			float cw = colW();
			for (int i = 0; i < mods.size(); i++) {
				float cx = cardX(i);
				float cy = cardY(i);
				if (inside(mx, my, cx, cy, cw, CARD_H)) {
					Module m = mods.get(i);
					boolean onDots = inside(mx, my, cardDotsCX(cx) - 15f, cy, 30f, CARD_H);
					if (right || (left && onDots)) {
						if (sheet.isOpen() && sheet.module() == m && !right) {
							sheet.close();
						} else {
							sheet.open(m);
						}
					} else if (left) {
						m.toggle();
					}
					return true;
				}
			}
		}

		// Top bar empty area drags the main Liquid Glass window
		if (left && inside(mx, my, winX, winY, W, TOP_H)) {
			draggingWindow = true;
			dragDX = mx - winX;
			dragDY = my - winY;
			return true;
		}

		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (closing) {
			return true;
		}
		float mx = vx(event.x());
		float my = vy(event.y());
		if (draggingWindow) {
			float s = scale();
			winX = clampWindowX(mx - dragDX, width / s);
			winY = clampWindowY(my - dragDY, height / s);
			return true;
		}
		sheet.mouseDragged(mx, my);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingWindow = false;
		sheet.mouseReleased();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (closing) {
			return true;
		}
		float mx = vx(x);
		float my = vy(y);
		if (sheet.isOpen() && sheet.contains(mx, my)) {
			sheet.scroll(scrollY);
			return true;
		}
		scrollTarget = Math.max(0f, Math.min(maxScroll(visibleModules().size()), scrollTarget - (float) scrollY * 42f));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (closing) {
			return true;
		}
		int key = event.key();
		if (sheet.keyPressed(key)) {
			return true;
		}
		if (searchFocused) {
			if (key == InputConstants.KEY_BACKSPACE && !search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
				scrollTarget = 0f;
			} else if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) {
				searchFocused = false;
			}
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE && sheet.isOpen()) {
			sheet.close();
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE || VisualClient.get().clickGuiKey().matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (closing) {
			return true;
		}
		if (searchFocused && search.length() < 28 && Character.isValidCodePoint(event.codepoint())
				&& !Character.isISOControl(event.codepoint())) {
			search += new String(Character.toChars(event.codepoint()));
			scrollTarget = 0f;
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		if (!closing) {
			closing = true;
			open.setDuration(130);
			open.animateTo(0);
		}
	}

	@Override
	public void removed() {
		scrollByTab.put(tab, scrollTarget);
		VisualClient.get().saveConfig();
	}

	// ---- LiquidGlassSheet.Host ----

	@Override
	public float winX() {
		return winX;
	}

	@Override
	public float winY() {
		return winY;
	}

	@Override
	public float winW() {
		return W;
	}

	@Override
	public float winH() {
		return H;
	}

	@Override
	public float viewW() {
		return width / scale();
	}

	@Override
	public float viewH() {
		return height / scale();
	}

	// ---- programmatic helpers & GameTest accessors ----

	public void openTab(Category c) {
		scrollByTab.put(tab, scrollTarget);
		tab = c;
		search = "";
		scroll = scrollTarget = scrollByTab.getOrDefault(c, 0f);
		tabSlide.animateTo(c.ordinal());
	}

	public void setSearch(String query) {
		search = query == null ? "" : query;
		searchFocused = !search.isEmpty();
		scroll = scrollTarget = 0f;
	}

	public void openSettings(Module m) {
		sheet.open(m);
	}

	public boolean isSettingsOpen() {
		return sheet.isOpen();
	}

	/** Current window origin {x, y} in layout units. */
	public float[] windowPosLayout() {
		return new float[]{winX, winY};
	}

	/** Empty draggable point on the top bar in GUI units for drag testing. */
	public float[] headerDragPointGui() {
		float s = scale();
		return new float[]{(winX + 210f) * s, (winY + TOP_H * 0.5f) * s};
	}

	/** Card bounds {x, y, w, h, toggleCX, cy, dotsCX, cy} in GUI units, or null when not on the current tab. */
	public float @Nullable [] cardBoundsGui(Module m) {
		List<Module> mods = visibleModules();
		int i = mods.indexOf(m);
		if (i < 0) {
			return null;
		}
		float s = scale();
		float cx = cardX(i);
		float cy = cardY(i);
		return new float[]{
				cx * s, cy * s, colW() * s, CARD_H * s,
				(cardToggleX(cx) + TOGGLE_W * 0.5f) * s, (cy + CARD_H * 0.5f) * s,
				cardDotsCX(cx) * s, (cy + CARD_H * 0.5f) * s
		};
	}

	/** Settings sheet geometry {x, y, w, h, dragX, dragY} in GUI units, or null when closed. */
	public float @Nullable [] settingsBoundsGui() {
		if (!sheet.isOpen()) {
			return null;
		}
		float s = scale();
		float[] b = sheet.boundsLayout();
		return new float[]{b[0] * s, b[1] * s, b[2] * s, b[3] * s, b[4] * s, b[5] * s};
	}

	/** Bounds {x, y, w, h} in GUI units of a visible setting row inside the open sheet, or null. */
	public float @Nullable [] settingRowBoundsGui(String settingName) {
		if (!sheet.isOpen()) {
			return null;
		}
		float[] r = sheet.rowBoundsLayout(settingName);
		if (r == null) {
			return null;
		}
		float s = scale();
		return new float[]{r[0] * s, r[1] * s, r[2] * s, r[3] * s};
	}
}
