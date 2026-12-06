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
public class ClickGuiScreen extends Screen {
	static final float W = 980;
	static final float H = 600;
	static final float RADIUS = 17;
	private static final float TOP = 48;
	private static final float CONTENT_GAP = 22;
	private static final float PAD = 24;
	private static final float GUTTER = 38;
	private static final float CARD_H = 43;
	private static final float ROW_GAP = 7;
	private static final float DOCK_GAP = 16;
	private static final float DOCK_BTN = 32;
	private static final float DOCK_PAD = 5;
	private static final float ICON_STEP = 30;
	private static final float SEARCH_W = 190;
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
		float fit = Math.min(1f, Math.min((vw - 48) / W, (vh - 32) / (H + DOCK_GAP + DOCK_BTN + DOCK_PAD * 2)));
		return base * Math.max(0.3f, fit);
	}

	@Override
	protected void init() {
		float s = scale();
		float vw = width / s;
		float vh = height / s;
		float totalH = H + DOCK_GAP + DOCK_BTN + DOCK_PAD * 2;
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
		return winX + PAD + 22 + 14;
	}

	private float tabWidth(Category c) {
		return Fonts.width(Lang.tab(c), 15, true);
	}

	private static final float TAB_GAP = 26;

	private float rightIconsCenterY() {
		return winY + TOP / 2f + 4;
	}

	/** x centres of: spark, search, gear, avatar (right to left order reversed). */
	private float avatarX() {
		return winX + W - PAD - 24;
	}

	private float gearCX() {
		return avatarX() - 18;
	}

	private float searchCX() {
		return gearCX() - ICON_STEP;
	}

	private float sparkCX() {
		return searchCX() - ICON_STEP - searchAnim.getFloat() * (SEARCH_W - 20);
	}

	private float searchFieldX() {
		return searchCX() + 10 - SEARCH_W * searchAnim.getFloat();
	}

	float gearX() {
		return gearCX();
	}

	float gearY() {
		return rightIconsCenterY();
	}

	private float bodyY() {
		return winY + TOP + CONTENT_GAP - 8;
	}

	private float bodyH() {
		return winY + H - PAD + 4 - bodyY();
	}

	private float colW() {
		return (W - PAD * 2 - GUTTER) / 2f;
	}

	private float cardX(int i) {
		return winX + PAD + (i % 2) * (colW() + GUTTER);
	}

	private float cardY(int i) {
		return bodyY() + 8 + (i / 2) * (CARD_H + ROW_GAP) - scroll;
	}

	private float toggleX(float cardX) {
		return cardX + colW() - 16 - 36;
	}

	private float dotsCX(float cardX) {
		return toggleX(cardX) - 12 - 8;
	}

	private float dockW() {
		return 4 * DOCK_BTN + 3 * 6 + DOCK_PAD * 2;
	}

	private float dockX() {
		return winX + W / 2f - dockW() / 2f;
	}

	private float dockY() {
		return winY + H + DOCK_GAP;
	}

	// ---- drawing ----

	private void drawWindow(GuiGraphicsExtractor g, float mx, float my, float a) {
		float x = winX;
		float y = winY;
		Render2D.shadow(g, x, y + 20, W, H, RADIUS, 50, ColorUtil.multiplyAlpha(0xA6000000, a));
		Render2D.rect(g, x, y, W, H, RADIUS, ColorUtil.multiplyAlpha(Theme.window(), a));
		Render2D.outline(g, x, y, W, H, RADIUS, 1, ColorUtil.multiplyAlpha(0x12FFFFFF, a));

		// logo + tabs
		Icons.pulse(g, x + PAD + 11, y + TOP / 2f + 4, 18, ColorUtil.multiplyAlpha(Theme.accent(), a));
		float tx = tabsStartX();
		for (Category c : Category.values()) {
			float tw = tabWidth(c);
			boolean active = c == tab && search.isEmpty();
			boolean hover = inside(mx, my, tx - 6, y + 10, tw + 12, TOP - 8);
			float h = hover(c, hover);
			int col = active ? Theme.TEXT : ColorUtil.lerp(Theme.TAB_IDLE, Theme.TEXT, h);
			Fonts.draw(g, Lang.tab(c), tx, y + TOP / 2f - 3.5f, 15, ColorUtil.multiplyAlpha(col, a), active);
			tx += tw + TAB_GAP;
		}

		// right side: spark, search, gear, avatar
		float iy = rightIconsCenterY();
		Icons.spark(g, sparkCX(), iy, ColorUtil.multiplyAlpha(Theme.SPARK, a));
		float sa = searchAnim.getFloat();
		if (sa > 0.01f) {
			float fx = searchFieldX();
			Render2D.rect(g, fx, iy - 14, SEARCH_W * sa, 28, 8, ColorUtil.multiplyAlpha(Theme.INSET, a * sa));
			Render2D.outline(g, fx, iy - 14, SEARCH_W * sa, 28, 8, 1,
					ColorUtil.multiplyAlpha(searchFocused ? ColorUtil.withAlpha(Theme.accent(), 0x90) : 0x14FFFFFF, a * sa));
			String shown = search.isEmpty() ? Lang.t("Search...") : search;
			if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
				shown = search + "|";
			}
			if (sa > 0.6f) {
				Fonts.draw(g, Fonts.trim(shown, 13, false, SEARCH_W - 44), fx + 10, iy - 6, 13,
						ColorUtil.multiplyAlpha(search.isEmpty() && !searchFocused ? Theme.TEXT_3 : Theme.TEXT, a * sa), false);
			}
		}
		boolean searchHover = inside(mx, my, searchCX() - 12, iy - 12, 24, 24);
		Icons.search(g, searchCX(), iy, ColorUtil.multiplyAlpha(searchHover || sa > 0.5f ? Theme.TEXT : Theme.ICON, a));
		boolean gearHover = inside(mx, my, gearCX() - 12, iy - 12, 24, 24);
		Icons.gear(g, gearCX(), iy, ColorUtil.multiplyAlpha(gearHover || settingsPanel.isClientSettings() ? Theme.TEXT : Theme.ICON, a),
				ColorUtil.multiplyAlpha(Theme.WINDOW | 0xFF000000, a));
		drawAvatar(g, avatarX(), iy - 12, a);

		// module cards
		List<Module> mods = visibleModules();
		float bodyY = bodyY();
		float bodyH = bodyH();
		int rows = (mods.size() + 1) / 2;
		float contentH = 8 + rows * (CARD_H + ROW_GAP) - ROW_GAP + 8;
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
			Fonts.drawCentered(g, Lang.t("Nothing found"), x + W / 2f, bodyY + 40, 14, ColorUtil.multiplyAlpha(Theme.TEXT_3, a), false);
		}
		g.disableScissor();
	}

	private void drawAvatar(GuiGraphicsExtractor g, float x, float y, float a) {
		Render2D.rect(g, x - 1, y - 1, 26, 26, 8, ColorUtil.multiplyAlpha(0x22FFFFFF, a));
		if (minecraft.player != null && a > 0.5f) {
			g.pose().pushMatrix();
			g.pose().translate(x + 2, y + 2);
			g.pose().scale(20 / 8f, 20 / 8f);
			PlayerFaceExtractor.extractRenderState(g, minecraft.player.getSkin(), 0, 0, 8);
			g.pose().popMatrix();
		}
		Render2D.circle(g, x + 22, y + 22, 4.5f, ColorUtil.multiplyAlpha(Theme.WINDOW | 0xFF000000, a));
		Render2D.circle(g, x + 22, y + 22, 3, ColorUtil.multiplyAlpha(Theme.ONLINE, a));
	}

	private void drawCard(GuiGraphicsExtractor g, Module m, float x, float y, float w, float mx, float my, boolean hover, float a) {
		float h = hover(m, hover);
		float on = toggleAnim(m).getFloat();
		int fill = ColorUtil.lerp(Theme.CARD_IDLE, Theme.CARD_ON, Math.max(on, h));
		if (on > 0.01f) {
			Render2D.shadow(g, x, y, w, CARD_H, Theme.RADIUS_CARD, 8, ColorUtil.multiplyAlpha(ColorUtil.withAlpha(Theme.accent(), 0x30), a * on));
		}
		Render2D.rect(g, x, y, w, CARD_H, Theme.RADIUS_CARD, ColorUtil.multiplyAlpha(fill, a));
		if (on > 0.01f) {
			Render2D.outline(g, x, y, w, CARD_H, Theme.RADIUS_CARD, 1, ColorUtil.multiplyAlpha(ColorUtil.withAlpha(Theme.accent(), 0x80), a * on));
		} else if (h > 0.01f) {
			Render2D.outline(g, x, y, w, CARD_H, Theme.RADIUS_CARD, 1, ColorUtil.multiplyAlpha(0x0EFFFFFF, a * h));
		}
		int nameColor = ColorUtil.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, Math.max(on, h * 0.6f));
		Fonts.draw(g, Fonts.trim(m.getName(), 14, false, w - 120), x + 16, y + (CARD_H - 14) / 2f + 1.5f, 14,
				ColorUtil.multiplyAlpha(nameColor, a), false);

		// capsule toggle 36x20, knob 14
		float tw = 36;
		float th = 20;
		float tx = toggleX(x);
		float ty = y + (CARD_H - th) / 2f;
		Render2D.rect(g, tx, ty, tw, th, th / 2f, ColorUtil.multiplyAlpha(ColorUtil.lerp(Theme.TOGGLE_OFF, Theme.accent(), on), a));
		float knobX = tx + th / 2f + (tw - th) * on;
		Render2D.circle(g, knobX, ty + th / 2f, 7, ColorUtil.multiplyAlpha(ColorUtil.lerp(Theme.KNOB_OFF, 0xFFFFFFFF, on), a));

		// "..." settings button
		float dcx = dotsCX(x);
		boolean dotsHover = hover && inside(mx, my, dcx - 12, y, 24, CARD_H);
		Icons.dots(g, dcx, ty + th / 2f, ColorUtil.multiplyAlpha(dotsHover ? Theme.TEXT : Theme.DOTS, a));
	}

	private void drawDock(GuiGraphicsExtractor g, float mx, float my, float a) {
		float dx = dockX();
		float dy = dockY();
		float dh = DOCK_BTN + DOCK_PAD * 2;
		Render2D.shadow(g, dx, dy + 6, dockW(), dh, 12, 18, ColorUtil.multiplyAlpha(0x80000000, a));
		Render2D.rect(g, dx, dy, dockW(), dh, 12, ColorUtil.multiplyAlpha(0xF214131A, a));
		Render2D.outline(g, dx, dy, dockW(), dh, 12, 1, ColorUtil.multiplyAlpha(0x14FFFFFF, a));
		int active = settingsPanel.isClientSettings() ? 3 : dockActive;
		for (int i = 0; i < 4; i++) {
			float bx = dx + DOCK_PAD + i * (DOCK_BTN + 6);
			float by = dy + DOCK_PAD;
			boolean hover = inside(mx, my, bx, by, DOCK_BTN, DOCK_BTN);
			if (i == active) {
				Render2D.rect(g, bx, by, DOCK_BTN, DOCK_BTN, 8, ColorUtil.multiplyAlpha(Theme.accent(), a));
			} else if (hover) {
				Render2D.rect(g, bx, by, DOCK_BTN, DOCK_BTN, 8, ColorUtil.multiplyAlpha(0x12FFFFFF, a));
			}
			int c = ColorUtil.multiplyAlpha(i == active || hover ? Theme.TEXT : Theme.ICON, a);
			float icx = bx + DOCK_BTN / 2f;
			float icy = by + DOCK_BTN / 2f;
			switch (i) {
				case 0 -> Icons.sliders(g, icx, icy, c);
				case 1 -> Icons.map(g, icx, icy, c);
				case 2 -> Icons.cloud(g, icx, icy, c);
				default -> Icons.palette(g, icx, icy, c, i == active ? Theme.accent() : Theme.WINDOW | 0xFF000000);
			}
		}
	}

	private int dockButtonAt(float mx, float my) {
		for (int i = 0; i < 4; i++) {
			if (inside(mx, my, dockX() + DOCK_PAD + i * (DOCK_BTN + 6), dockY() + DOCK_PAD, DOCK_BTN, DOCK_BTN)) {
				return i;
			}
		}
		return -1;
	}

	List<Module> visibleModules() {
		if (!search.isEmpty()) {
			return VisualClient.get().modules().search(search);
		}
		return VisualClient.get().modules().byCategory(tab);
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
			int dock = dockButtonAt(mx, my);
			if (dock >= 0) {
				return clickDock(dock);
			}
			settingsPanel.close();
			return true;
		}
		float iy = rightIconsCenterY();
		if (inside(mx, my, searchCX() - 12, iy - 14, 24, 28) || searchAnim.getFloat() > 0.5f
				&& inside(mx, my, searchFieldX(), iy - 14, SEARCH_W, 28)) {
			searchFocused = true;
			return true;
		}
		searchFocused = false;
		float tx = tabsStartX();
		for (Category c : Category.values()) {
			float tw = tabWidth(c);
			if (inside(mx, my, tx - 6, winY + 10, tw + 12, TOP - 8)) {
				openTab(c);
				return true;
			}
			tx += tw + TAB_GAP;
		}
		if (inside(mx, my, gearCX() - 12, iy - 12, 24, 24)) {
			settingsPanel.open(VisualClient.get().modules().get(ClientSettings.class));
			return true;
		}
		int dock = dockButtonAt(mx, my);
		if (dock >= 0) {
			return clickDock(dock);
		}
		List<Module> mods = visibleModules();
		if (my >= bodyY() && my <= bodyY() + bodyH()) {
			for (int i = 0; i < mods.size(); i++) {
				float cx = cardX(i);
				float cy = cardY(i);
				if (inside(mx, my, cx, cy, colW(), CARD_H)) {
					Module m = mods.get(i);
					if (button == 1 || inside(mx, my, dotsCX(cx) - 12, cy, 24, CARD_H)) {
						settingsPanel.open(m);
					} else if (button == 0) {
						m.toggle();
					}
					return true;
				}
			}
		}
		if (button == 0 && inside(mx, my, winX, winY, W, TOP)) {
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

	public void openSettings(Module m) {
		settingsPanel.open(m);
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
		return new float[]{cardX(i) * s, cardY(i) * s, colW() * s, CARD_H * s, (toggleX(cardX(i)) + 18) * s, (cardY(i) + CARD_H / 2f) * s};
	}
}
