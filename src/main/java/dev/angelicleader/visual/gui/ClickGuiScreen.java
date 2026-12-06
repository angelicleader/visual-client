package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.render.Ui;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ClickGUI (Right Shift), rebuilt from the reference video (06:26-07:00 analysed frame by frame):
 * one centred acrylic window; top bar = pulse logo, text tabs Visuals / HUD / Utilities (active = white semibold,
 * no pill), on the right a spark icon, search, gear and the player's face with an online dot; two columns of
 * module cards (name, "...", capsule toggle); a floating dock under the window with four icons, the active one a
 * filled accent square. Layout constants are pixels of the 1080p reference at the reference UI scale 1.2.
 */
public class ClickGuiScreen extends Screen implements SettingsPanel.Host {
	// measured on the 1080p trailer frame 06:28 (UI Scale 1,2): window 958x598, header centre 47 px from the top,
	// first card 107 px down, cards 440x60 with a 72 px pitch, 28 px side padding, 21 px gutter, dock 226x66
	// overlapping the window's bottom edge by 26 px
	static final float W = 958;
	static final float H = 598;
	static final float RADIUS = 12;
	private static final float HEADER_CY = 47;
	private static final float CARDS_TOP = 107;
	private static final float PAD = 28;
	private static final float GUTTER = 21;
	private static final float CARD_H = 60;
	private static final float ROW_GAP = 12;
	private static final float NAME_SIZE = 16;
	private static final float TAB_SIZE = 16;
	private static final float TAB_GAP = 34;
	private static final float TOGGLE_W = 38;
	private static final float TOGGLE_H = 23;
	private static final float DOCK_OVERLAP = 26;
	private static final float DOCK_BTN = 38;
	private static final float DOCK_STEP = 53;
	private static final float DOCK_PAD = 14;
	private static final float SEARCH_W = 210;
	private static final float REFERENCE_UI_SCALE = 1.2f;

	private static float winX = Float.NaN;
	private static float winY = Float.NaN;
	private static Category tab = Category.VISUALS;
	private static final Map<Category, Float> scrollByTab = new HashMap<>();

	private final Animation open = new Animation(0, 180, Easing.OUT_CUBIC);
	private final Animation searchAnim = new Animation(0, 160, Easing.OUT_CUBIC);
	private final Map<Module, Animation> toggleAnims = new HashMap<>();
	private final Map<Object, Animation> hoverAnims = new HashMap<>();
	private final SettingsPanel settingsPanel = new SettingsPanel(this);
	private String search = "";
	private boolean searchFocused;
	private boolean draggingWindow;
	private float dragDX;
	private float dragDY;
	private float scroll;
	private float scrollTarget;
	private boolean closing;
	private boolean closeRequested;
	private int dockActive;

	public ClickGuiScreen() {
		super(Component.literal("Visual ClickGUI"));
	}

	/** Opens the GUI with the settings popup of a module already open (used by the HUD editor). */
	public static ClickGuiScreen withSettings(Module module) {
		ClickGuiScreen s = new ClickGuiScreen();
		s.settingsPanel.open(module);
		return s;
	}

	/** GUI units per layout unit; shrinks so the window and dock always fit the screen. */
	static float scale() {
		Minecraft mc = Minecraft.getInstance();
		float base = Ui.px() * Theme.uiScale() / REFERENCE_UI_SCALE;
		float vw = mc.getWindow().getGuiScaledWidth() / base;
		float vh = mc.getWindow().getGuiScaledHeight() / base;
		float fit = Math.min(1f, Math.min((vw - 48) / W, (vh - 32) / totalHeight()));
		return base * Math.max(0.3f, fit);
	}

	private static float totalHeight() {
		return H - DOCK_OVERLAP + DOCK_BTN + DOCK_PAD * 2;
	}

	@Override
	protected void init() {
		float s = scale();
		float vw = width / s;
		float vh = height / s;
		float totalH = totalHeight();
		if (Float.isNaN(winX) || winX < -W + 80 || winX > vw - 80 || winY < 0 || winY > vh - 60
				|| winX + W > vw + 1 || winY + totalH > vh + 1) {
			winX = (vw - W) / 2f;
			winY = Math.max(12, (vh - totalH) / 2f);
		}
		open.snapTo(0);
		open.animateTo(1);
		scroll = scrollTarget = scrollByTab.getOrDefault(tab, 0f);
	}

	float vx(double mouseX) {
		return (float) (mouseX / scale());
	}

	float vy(double mouseY) {
		return (float) (mouseY / scale());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		ClientSettings cs = VisualClient.get().modules().get(ClientSettings.class);
		if (cs.menuBlur.isEnabled() && minecraft.options.getMenuBackgroundBlurriness() >= 1) {
			g.blurBeforeThisStratum();
		}
		float t = open.getFloat();
		g.fillGradient(0, 0, width, height, ColorUtil.multiplyAlpha(0x700A0A10, t), ColorUtil.multiplyAlpha(0x900A0A10, t));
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
		scroll += (scrollTarget - scroll) * 0.35f;
		searchAnim.animateTo(searchFocused || !search.isEmpty() ? 1 : 0);

		g.pose().pushMatrix();
		g.pose().scale(s, s);
		float cx = winX + W / 2f;
		float cy = winY + H / 2f;
		float pop = 0.96f + 0.04f * a;
		g.pose().translate(cx, cy + (1 - a) * 10);
		g.pose().scale(pop, pop);
		g.pose().translate(-cx, -cy);

		drawWindow(g, mx, my, a);
		drawDock(g, mx, my, a);
		if (settingsPanel.isOpen()) {
			settingsPanel.draw(g, mx, my, a);
		}
		g.pose().popMatrix();
	}

	// ---- geometry shared by drawing and hit tests ----

	private float tabsStartX() {
		return winX + 87;
	}

	private float tabWidth(Category c) {
		return Fonts.width(Lang.tab(c), TAB_SIZE, false);
	}

	private float rightIconsCenterY() {
		return winY + HEADER_CY;
	}

	private float avatarX() {
		return winX + W - 27 - 39;
	}

	private float headerSeparatorX() {
		return winX + W - 91;
	}

	private float gearCX() {
		return winX + W - 125;
	}

	private float searchCX() {
		return winX + W - 169;
	}

	private float sparkCX() {
		return winX + W - 212 - searchAnim.getFloat() * (SEARCH_W - 24);
	}

	private float searchFieldX() {
		return searchCX() + 14 - SEARCH_W * searchAnim.getFloat();
	}

	float gearX() {
		return gearCX();
	}

	float gearY() {
		return rightIconsCenterY();
	}

	private float bodyY() {
		return winY + CARDS_TOP - 10;
	}

	private float bodyH() {
		return winY + H - bodyY();
	}

	private float colW() {
		return (W - PAD * 2 - GUTTER) / 2f;
	}

	private float cardX(int i) {
		return winX + PAD + (i % 2) * (colW() + GUTTER);
	}

	private float cardY(int i) {
		return winY + CARDS_TOP + (i / 2) * (CARD_H + ROW_GAP) - scroll;
	}

	private float toggleX(float cardX) {
		return cardX + colW() - 23 - TOGGLE_W;
	}

	private float dotsCX(float cardX) {
		return toggleX(cardX) - 30;
	}

	private float dockW() {
		return 3 * DOCK_STEP + DOCK_BTN + DOCK_PAD * 2;
	}

	private float dockX() {
		return winX + W / 2f - dockW() / 2f;
	}

	private float dockY() {
		return winY + H - DOCK_OVERLAP;
	}

	private float dockButtonX(int i) {
		return dockX() + DOCK_PAD + i * DOCK_STEP;
	}

	// ---- drawing ----

	private void drawWindow(GuiGraphicsExtractor g, float mx, float my, float a) {
		float x = winX;
		float y = winY;
		Render2D.shadow(g, x, y + 16, W, H, RADIUS, 44, ColorUtil.multiplyAlpha(0x8C000000, a));
		Render2D.rect(g, x, y, W, H, RADIUS, ColorUtil.multiplyAlpha(Theme.window(), a));
		Render2D.outline(g, x, y, W, H, RADIUS, 1, ColorUtil.multiplyAlpha(0x0CFFFFFF, a));

		// logo + tabs with thin separators
		float hy = y + HEADER_CY;
		Icons.pulse(g, x + 47, hy, 21, ColorUtil.multiplyAlpha(Theme.accent(), a));
		float tx = tabsStartX();
		Category[] cats = Category.values();
		for (int ci = 0; ci < cats.length; ci++) {
			Category c = cats[ci];
			float tw = tabWidth(c);
			boolean active = c == tab && search.isEmpty();
			boolean hover = inside(mx, my, tx - 8, hy - 16, tw + 16, 32);
			float h = hover(c, hover);
			int col = active ? Theme.TEXT : ColorUtil.lerp(Theme.TAB_IDLE, 0xFFB4B4BE, h);
			Fonts.draw(g, Lang.tab(c), tx, hy - TAB_SIZE / 2f, TAB_SIZE, ColorUtil.multiplyAlpha(col, a), false);
			tx += tw + TAB_GAP;
			if (ci < cats.length - 1) {
				Render2D.rect(g, tx - TAB_GAP / 2f - 0.5f, hy - 7, 1, 14, 0, ColorUtil.multiplyAlpha(Theme.SEPARATOR, a));
			}
		}

		// right side: spark, search, gear | avatar
		float iy = rightIconsCenterY();
		Icons.spark(g, sparkCX(), iy, ColorUtil.multiplyAlpha(Theme.SPARK, a));
		float sa = searchAnim.getFloat();
		if (sa > 0.01f) {
			float fx = searchFieldX();
			Render2D.rect(g, fx, iy - 16, SEARCH_W * sa, 32, 7, ColorUtil.multiplyAlpha(Theme.INSET, a * sa));
			Render2D.outline(g, fx, iy - 16, SEARCH_W * sa, 32, 7, 1,
					ColorUtil.multiplyAlpha(searchFocused ? ColorUtil.withAlpha(Theme.accent(), 0x90) : 0x14FFFFFF, a * sa));
			String shown = search.isEmpty() ? Lang.t("Search...") : search;
			if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
				shown = search + "|";
			}
			if (sa > 0.6f) {
				Fonts.draw(g, Fonts.trim(shown, 14, false, SEARCH_W - 48), fx + 12, iy - 7, 14,
						ColorUtil.multiplyAlpha(search.isEmpty() && !searchFocused ? Theme.TEXT_3 : Theme.TEXT, a * sa), false);
			}
		}
		boolean searchHover = inside(mx, my, searchCX() - 14, iy - 14, 28, 28);
		Icons.search(g, searchCX(), iy, ColorUtil.multiplyAlpha(searchHover || sa > 0.5f ? Theme.TEXT : Theme.ICON, a));
		boolean gearHover = inside(mx, my, gearCX() - 14, iy - 14, 28, 28);
		Icons.gear(g, gearCX(), iy, ColorUtil.multiplyAlpha(gearHover || settingsPanel.isClientSettings() ? Theme.TEXT : Theme.ICON, a),
				ColorUtil.multiplyAlpha(Theme.WINDOW | 0xFF000000, a));
		Render2D.rect(g, headerSeparatorX(), iy - 10, 1, 20, 0, ColorUtil.multiplyAlpha(Theme.SEPARATOR, a));
		drawAvatar(g, avatarX(), iy - 19.5f, a);

		// module cards
		List<Module> mods = visibleModules();
		float bodyY = bodyY();
		float bodyH = bodyH();
		int rows = (mods.size() + 1) / 2;
		// the list scrolls under the dock: last row must clear it
		float contentH = 10 + rows * (CARD_H + ROW_GAP) - ROW_GAP + DOCK_OVERLAP + 14;
		float maxScroll = Math.max(0, contentH - bodyH);
		scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		// the scissor rectangle is transformed by the current pose, so it takes layout coordinates
		g.enableScissor((int) Math.floor(x), (int) Math.floor(bodyY), (int) Math.ceil(x + W), (int) Math.ceil(bodyY + bodyH));
		boolean blockHover = settingsPanel.isOpen();
		for (int i = 0; i < mods.size(); i++) {
			float cx = cardX(i);
			float cy = cardY(i);
			if (cy + CARD_H < bodyY - 2 || cy > bodyY + bodyH + 2) {
				continue;
			}
			boolean hover = !blockHover && inside(mx, my, cx, cy, colW(), CARD_H) && my >= bodyY && my <= bodyY + bodyH;
			drawCard(g, mods.get(i), cx, cy, colW(), mx, my, hover, a);
		}
		if (mods.isEmpty()) {
			Fonts.drawCentered(g, Lang.t("Nothing found"), x + W / 2f, bodyY + 60, 16, ColorUtil.multiplyAlpha(Theme.TEXT_3, a), false);
		}
		g.disableScissor();
	}

	private void drawAvatar(GuiGraphicsExtractor g, float x, float y, float a) {
		float sz = 39;
		Render2D.rect(g, x, y, sz, sz, 10, ColorUtil.multiplyAlpha(0x1AFFFFFF, a));
		if (minecraft.player != null && a > 0.5f) {
			g.pose().pushMatrix();
			g.pose().translate(x + 5, y + 5);
			g.pose().scale((sz - 10) / 8f, (sz - 10) / 8f);
			PlayerFaceExtractor.extractRenderState(g, minecraft.player.getSkin(), 0, 0, 8);
			g.pose().popMatrix();
		}
		Render2D.circle(g, x + sz - 4, y + sz - 4, 5, ColorUtil.multiplyAlpha(Theme.WINDOW | 0xFF000000, a));
		Render2D.circle(g, x + sz - 4, y + sz - 4, 3.3f, ColorUtil.multiplyAlpha(Theme.ONLINE, a));
	}

	private void drawCard(GuiGraphicsExtractor g, Module m, float x, float y, float w, float mx, float my, boolean hover, float a) {
		float h = hover(m, hover);
		float on = toggleAnim(m).getFloat();
		int fill = ColorUtil.lerp(Theme.CARD_IDLE, Theme.CARD_ON, Math.max(on, h * 0.7f));
		Render2D.rect(g, x, y, w, CARD_H, Theme.RADIUS_CARD, ColorUtil.multiplyAlpha(fill, a));
		int nameColor = ColorUtil.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, Math.max(on, h * 0.55f));
		Fonts.draw(g, Fonts.trim(Lang.name(m), NAME_SIZE, false, w - 150), x + 24, y + (CARD_H - NAME_SIZE) / 2f, NAME_SIZE,
				ColorUtil.multiplyAlpha(nameColor, a), false);

		// capsule toggle 38x23, knob 17
		float tx = toggleX(x);
		float ty = y + (CARD_H - TOGGLE_H) / 2f;
		Render2D.rect(g, tx, ty, TOGGLE_W, TOGGLE_H, TOGGLE_H / 2f, ColorUtil.multiplyAlpha(ColorUtil.lerp(Theme.TOGGLE_OFF, Theme.accent(), on), a));
		float knobX = tx + TOGGLE_H / 2f + (TOGGLE_W - TOGGLE_H) * on;
		Render2D.circle(g, knobX, ty + TOGGLE_H / 2f, 8.5f, ColorUtil.multiplyAlpha(ColorUtil.lerp(Theme.KNOB_OFF, 0xFFFFFFFF, on), a));

		// "..." settings button
		float dcx = dotsCX(x);
		boolean dotsHover = hover && inside(mx, my, dcx - 14, y, 28, CARD_H);
		Icons.dots(g, dcx, ty + TOGGLE_H / 2f, ColorUtil.multiplyAlpha(dotsHover ? Theme.TEXT : Theme.DOTS, a));
	}

	private void drawDock(GuiGraphicsExtractor g, float mx, float my, float a) {
		float dx = dockX();
		float dy = dockY();
		float dh = DOCK_BTN + DOCK_PAD * 2;
		Render2D.shadow(g, dx, dy + 6, dockW(), dh, 10, 18, ColorUtil.multiplyAlpha(0x90000000, a));
		Render2D.rect(g, dx, dy, dockW(), dh, 10, ColorUtil.multiplyAlpha(Theme.DOCK, a));
		Render2D.outline(g, dx, dy, dockW(), dh, 10, 1, ColorUtil.multiplyAlpha(0x0EFFFFFF, a));
		int active = settingsPanel.isClientSettings() ? 3 : dockActive;
		for (int i = 0; i < 4; i++) {
			float bx = dockButtonX(i);
			float by = dy + DOCK_PAD;
			boolean hover = inside(mx, my, bx, by, DOCK_BTN, DOCK_BTN);
			if (i == active) {
				Render2D.rect(g, bx, by, DOCK_BTN, DOCK_BTN, 6, ColorUtil.multiplyAlpha(Theme.accent(), a));
			} else if (hover) {
				Render2D.rect(g, bx, by, DOCK_BTN, DOCK_BTN, 6, ColorUtil.multiplyAlpha(0x10FFFFFF, a));
			}
			int c = ColorUtil.multiplyAlpha(i == active ? Theme.TEXT : hover ? 0xFFC8C8D0 : Theme.ICON, a);
			float icx = bx + DOCK_BTN / 2f;
			float icy = by + DOCK_BTN / 2f;
			switch (i) {
				case 0 -> Icons.sliders(g, icx, icy, c);
				case 1 -> Icons.map(g, icx, icy, c);
				case 2 -> Icons.calendar(g, icx, icy, c);
				default -> Icons.hexGear(g, icx, icy, c);
			}
		}
	}

	private int dockButtonAt(float mx, float my) {
		for (int i = 0; i < 4; i++) {
			if (inside(mx, my, dockButtonX(i), dockY() + DOCK_PAD, DOCK_BTN, DOCK_BTN)) {
				return i;
			}
		}
		return -1;
	}

	List<Module> visibleModules() {
		List<Module> list = new java.util.ArrayList<>(search.isEmpty()
				? VisualClient.get().modules().byCategory(tab)
				: VisualClient.get().modules().search(search));
		// the client settings live behind the gear, not on a card
		list.removeIf(m -> m instanceof ClientSettings);
		java.util.Locale l = java.util.Locale.ROOT;
		list.sort(java.util.Comparator.comparing((Module m) -> Lang.name(m).toLowerCase(l)));
		return list;
	}

	Animation toggleAnim(Module m) {
		Animation an = toggleAnims.computeIfAbsent(m, k -> new Animation(m.isEnabled() ? 1 : 0, 140, Easing.OUT_CUBIC));
		an.animateTo(m.isEnabled() ? 1 : 0);
		return an;
	}

	float hover(Object key, boolean hovered) {
		Animation an = hoverAnims.computeIfAbsent(key, k -> new Animation(0, 90, Easing.OUT_QUAD));
		an.animateTo(hovered ? 1 : 0);
		return an.getFloat();
	}

	static boolean inside(float mx, float my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	float winX() {
		return winX;
	}

	@Override
	public float areaX() {
		return winX;
	}

	@Override
	public float areaY() {
		return winY;
	}

	@Override
	public float areaW() {
		return W;
	}

	@Override
	public float areaH() {
		return H;
	}

	@Override
	public float viewportW() {
		return width / scale();
	}

	@Override
	public float viewportH() {
		return height / scale();
	}

	float winY() {
		return winY;
	}

	// ---- input ----

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		float mx = vx(event.x());
		float my = vy(event.y());
		int button = event.button();
		if (settingsPanel.isOpen()) {
			if (settingsPanel.mouseClicked(mx, my, button)) {
				return true;
			}
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				int dock = dockButtonAt(mx, my);
				if (dock >= 0) {
					return clickDock(dock);
				}
			}
			settingsPanel.close();
			return true;
		}
		float iy = rightIconsCenterY();
		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			int dockHit = dockButtonAt(mx, my);
			if (dockHit >= 0) {
				return clickDock(dockHit);
			}
			if (inside(mx, my, searchCX() - 14, iy - 16, 28, 32) || searchAnim.getFloat() > 0.5f
					&& inside(mx, my, searchFieldX(), iy - 16, SEARCH_W, 32)) {
				searchFocused = true;
				return true;
			}
			searchFocused = false;
			float tx = tabsStartX();
			for (Category c : Category.values()) {
				float tw = tabWidth(c);
				if (inside(mx, my, tx - 8, iy - 16, tw + 16, 32)) {
					openTab(c);
					return true;
				}
				tx += tw + TAB_GAP;
			}
			if (inside(mx, my, gearCX() - 14, iy - 14, 28, 28)) {
				settingsPanel.open(VisualClient.get().modules().get(ClientSettings.class));
				return true;
			}
		} else {
			searchFocused = false;
		}
		List<Module> mods = visibleModules();
		if (my >= bodyY() && my <= bodyY() + bodyH() && !inside(mx, my, dockX(), dockY(), dockW(), DOCK_BTN + DOCK_PAD * 2)) {
			for (int i = 0; i < mods.size(); i++) {
				float cx = cardX(i);
				float cy = cardY(i);
				if (inside(mx, my, cx, cy, colW(), CARD_H)) {
					Module m = mods.get(i);
					if (button == InputConstants.MOUSE_BUTTON_RIGHT
							|| (button == InputConstants.MOUSE_BUTTON_LEFT && inside(mx, my, dotsCX(cx) - 12, cy, 24, CARD_H))) {
						settingsPanel.openAt(m, cx, cy, colW(), i % 2 == 0);
					} else if (button == InputConstants.MOUSE_BUTTON_LEFT) {
						m.toggle();
					}
					return true;
				}
			}
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && inside(mx, my, winX, winY, W, CARDS_TOP - 14)) {
			draggingWindow = true;
			dragDX = mx - winX;
			dragDY = my - winY;
			return true;
		}
		// clicks never reach the world while the GUI is open
		return true;
	}

	private boolean clickDock(int i) {
		switch (i) {
			case 0 -> {
				dockActive = 0;
				settingsPanel.close();
			}
			case 1 -> minecraft.gui.setScreen(new HudEditorScreen(this));
			case 2 -> {
				VisualClient.get().saveConfig();
				VisualClient.get().notifications().push(Lang.t("Config"), Lang.t("Saved"), Notification.Type.SUCCESS, 2800);
			}
			default -> settingsPanel.open(VisualClient.get().modules().get(ClientSettings.class));
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingWindow = false;
		settingsPanel.mouseReleased();
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		float mx = vx(event.x());
		float my = vy(event.y());
		if (draggingWindow) {
			float s = scale();
			winX = Math.max(-W + 80, Math.min(width / s - 80, mx - dragDX));
			winY = Math.max(0, Math.min(height / s - 40, my - dragDY));
			return true;
		}
		settingsPanel.mouseDragged(mx, my);
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (settingsPanel.isOpen()) {
			settingsPanel.scroll(scrollY);
			return true;
		}
		scrollTarget -= (float) scrollY * 40f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (settingsPanel.keyPressed(key)) {
			return true;
		}
		if (searchFocused) {
			if (key == InputConstants.KEY_BACKSPACE && !search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
			} else if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) {
				searchFocused = false;
			}
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE && settingsPanel.isOpen()) {
			settingsPanel.close();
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
		if (searchFocused && search.length() < 24 && Character.isValidCodePoint(event.codepoint())
				&& !Character.isISOControl(event.codepoint())) {
			search += new String(Character.toChars(event.codepoint()));
			scrollTarget = 0;
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		if (!closing) {
			closing = true;
			open.setDuration(120);
			open.animateTo(0);
		}
	}

	@Override
	public void removed() {
		scrollByTab.put(tab, scrollTarget);
		VisualClient.get().saveConfig();
	}

	/** Opens a module's popup next to its card when the card is on the current tab, centred otherwise. */
	public void openSettings(Module m) {
		List<Module> mods = visibleModules();
		int i = mods.indexOf(m);
		if (i >= 0) {
			settingsPanel.openAt(m, cardX(i), cardY(i), colW(), i % 2 == 0);
		} else {
			settingsPanel.open(m);
		}
	}

	public void openTab(Category c) {
		scrollByTab.put(tab, scrollTarget);
		tab = c;
		search = "";
		scroll = scrollTarget = scrollByTab.getOrDefault(c, 0f);
	}

	public void setSearch(String query) {
		search = query == null ? "" : query;
		searchFocused = !search.isEmpty();
		scroll = scrollTarget = 0;
	}

	/** Card geometry of a module in GUI units, or null when not on the current tab (used by the in-game test). */
	public float[] cardBoundsGui(Module m) {
		List<Module> mods = visibleModules();
		int i = mods.indexOf(m);
		if (i < 0) {
			return null;
		}
		float s = scale();
		// x, y, w, h of the card and the toggle centre, all in GUI units (screen space, ignoring the open animation)
		return new float[]{cardX(i) * s, cardY(i) * s, colW() * s, CARD_H * s, (toggleX(cardX(i)) + TOGGLE_W / 2f) * s, (cardY(i) + CARD_H / 2f) * s};
	}

	/** Centre {x, y} of a module card's "..." settings button in GUI units, or null when not visible. */
	public float[] cardDotsCenterGui(Module m) {
		List<Module> mods = visibleModules();
		int i = mods.indexOf(m);
		if (i < 0) {
			return null;
		}
		float s = scale();
		return new float[]{dotsCX(cardX(i)) * s, (cardY(i) + CARD_H / 2f) * s};
	}

	/** Window rectangle {x, y, w, h} in GUI units. */
	public float[] windowBoundsGui() {
		float s = scale();
		return new float[]{winX * s, winY * s, W * s, H * s};
	}

	/** Header bar rectangle {x, y, w, h} in GUI units. */
	public float[] headerBoundsGui() {
		float s = scale();
		return new float[]{winX * s, winY * s, W * s, (CARDS_TOP - 14) * s};
	}

	/** Card body viewport rectangle {x, y, w, h} in GUI units. */
	public float[] bodyBoundsGui() {
		float s = scale();
		return new float[]{winX * s, bodyY() * s, W * s, bodyH() * s};
	}

	/** Dock rectangle {x, y, w, h} in GUI units. */
	public float[] dockBoundsGui() {
		float s = scale();
		return new float[]{dockX() * s, dockY() * s, dockW() * s, (DOCK_BTN + DOCK_PAD * 2) * s};
	}

	/** Dock button rectangle {x, y, w, h} in GUI units for index 0..3. */
	public float[] dockButtonBoundsGui(int index) {
		float s = scale();
		return new float[]{dockButtonX(index) * s, (dockY() + DOCK_PAD) * s, DOCK_BTN * s, DOCK_BTN * s};
	}

	/** Category tab rectangle {x, y, w, h} in GUI units. */
	public float[] tabBoundsGui(Category target) {
		float s = scale();
		float tx = tabsStartX();
		float hy = winY + HEADER_CY;
		for (Category c : Category.values()) {
			float tw = tabWidth(c);
			if (c == target) {
				return new float[]{tx * s, (hy - 16) * s, tw * s, 32 * s};
			}
			tx += tw + TAB_GAP;
		}
		return null;
	}

	/** Header right-side controls {x, y, w, h} in GUI units: search, gear, avatar. */
	public float[] searchIconBoundsGui() {
		float s = scale();
		float iy = rightIconsCenterY();
		return new float[]{(searchCX() - 14) * s, (iy - 14) * s, 28 * s, 28 * s};
	}

	public float[] gearIconBoundsGui() {
		float s = scale();
		float iy = rightIconsCenterY();
		return new float[]{(gearCX() - 14) * s, (iy - 14) * s, 28 * s, 28 * s};
	}

	public float[] avatarBoundsGui() {
		float s = scale();
		float iy = rightIconsCenterY();
		return new float[]{avatarX() * s, (iy - 19.5f) * s, 39 * s, 39 * s};
	}

	public Category currentTab() {
		return tab;
	}

	public String searchText() {
		return search;
	}

	public List<Module> shownModules() {
		return visibleModules();
	}

	public boolean isSettingsOpen() {
		return settingsPanel.isOpen();
	}

	public Module settingsModule() {
		return settingsPanel.currentModule();
	}

	public float[] settingsPopupBoundsGui() {
		return settingsPanel.boundsGui(scale());
	}

	public float[] settingRowBoundsGui(String settingName) {
		return settingsPanel.rowBoundsGui(settingName, scale());
	}

	public List<float[]> allSettingRowBoundsGui() {
		return settingsPanel.allRowBoundsGui(scale());
	}

	public float[] settingsCloseButtonCenterGui() {
		return settingsPanel.closeButtonCenterGui(scale());
	}

	public float[] accentPresetCenterGui(int index) {
		return settingsPanel.accentPresetCenterGui(index, scale());
	}

	/** Resets saved window coordinates so init() recentres the window (used by layout tests). */
	public static void resetWindowPosition() {
		winX = Float.NaN;
		winY = Float.NaN;
	}
}
