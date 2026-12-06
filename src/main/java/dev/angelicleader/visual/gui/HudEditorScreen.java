package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.modules.hud.CooldownsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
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
 * HUD editor after the trailer (07:00 / 07:04 / 07:06, 1080p): world dimmed under a faint grid; every enabled
 * element carries a small label above it (icon + name, x on the right to hide it); disabled elements show a faded
 * label with a + to turn them on; a "Сетка / Свободное" switch at the top left (grid = magnetic snapping to edges,
 * centre and other elements with accent guide lines; free = no snapping, Alt does the same temporarily); a hint pill
 * at the bottom; right click opens the element's settings popup right next to it. Works in 1080p reference pixels.
 */
public class HudEditorScreen extends Screen implements SettingsPanel.Host {
	private static final float SNAP = 8;
	private static final float LABEL_H = 22;
	private static boolean gridMode = true;

	private final @Nullable Screen parent;
	private final SettingsPanel popup = new SettingsPanel(this);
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

	// popup host: the whole screen in ClickGUI layout units
	@Override
	public float areaX() {
		return 0;
	}

	@Override
	public float areaY() {
		return 0;
	}

	@Override
	public float areaW() {
		return width / ClickGuiScreen.scale();
	}

	@Override
	public float areaH() {
		return height / ClickGuiScreen.scale();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, width, height, 0x8C0A0A10);
		if (!gridMode) {
			return;
		}
		float k = k();
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		for (int x = 40; x < vw(); x += 40) {
			Render2D.rect(g, x, 0, 1, vh(), 0, 0x0AFFFFFF);
		}
		for (int y = 40; y < vh(); y += 40) {
			Render2D.rect(g, 0, y, vw(), 1, 0, 0x0AFFFFFF);
		}
		g.pose().popMatrix();
	}

	private static void moduleIcon(GuiGraphicsExtractor g, HudModule m, float cx, float cy, int c) {
		switch (m) {
			case TargetHud t -> Icons.person(g, cx, cy, c);
			case CooldownsHud t -> Icons.stopwatch(g, cx, cy, c);
			case PotionHud t -> Icons.flask(g, cx, cy, c);
			case KeystrokesHud t -> Icons.command(g, cx, cy, c);
			case Hotkeys t -> Icons.command(g, cx, cy, c);
			default -> Render2D.outline(g, cx - 5, cy - 5, 10, 10, 3, 1.3f, c);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		float k = k();
		float mx = mouseX / k;
		float my = mouseY / k;
		dev.angelicleader.visual.hud.HudRenderer.renderAll(g, minecraft.getDeltaTracker(), true);
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		if (dragging != null) {
			int guide = ColorUtil.withAlpha(Theme.accent(), 0xD0);
			if (guideX != null) {
				Render2D.rect(g, guideX - 0.5f, 0, 1.5f, vh(), 0, guide);
			}
			if (guideY != null) {
				Render2D.rect(g, 0, guideY - 0.5f, vw(), 1.5f, 0, guide);
			}
		}
		HudModule hovered = popup.isOpen() ? null : elementAt(mx, my);
		for (Module m : VisualClient.get().modules().getModules()) {
			if (!(m instanceof HudModule hud)) {
				continue;
			}
			float y = hud.getY(vh());
			float w = hud.getScaledWidth();
			boolean on = hud.isEnabled();
			float x = labelX(hud);
			boolean active = on && (hud == hovered || hud == dragging);
			float ly = labelY(hud);
			if (ly < 0) {
				// no room above (top edge): label to the right of the element, vertically centred
				x = Math.min(hud.getX(vw()) + w + 10, vw() - (40 + Fonts.width(Lang.name(hud), 13, false)) - 4);
				ly = y + hud.getScaledHeight() / 2f - LABEL_H / 2f + 2;
			}
			int labelColor = on ? (active ? Theme.TEXT : 0xFFE2E2E8) : 0x70E2E2E8;
			moduleIcon(g, hud, x + 6, ly + LABEL_H / 2f - 2, labelColor);
			String name = Lang.name(hud);
			Fonts.draw(g, name, x + 16, ly + LABEL_H / 2f - 8.5f, 13, labelColor, false);
			if (on) {
				float cx = Math.max(x + 16 + Fonts.width(name, 13, false) + 14, x < hud.getX(vw()) + w ? hud.getX(vw()) + w - 6 : 0);
				Render2D.circle(g, cx, ly + LABEL_H / 2f - 2, 7, active ? 0x40FFFFFF : 0x22FFFFFF);
				g.pose().pushMatrix();
				g.pose().translate(cx, ly + LABEL_H / 2f - 2);
				g.pose().scale(0.65f, 0.65f);
				Icons.close(g, 0, 0, active ? Theme.TEXT : 0xFFB0B0BA);
				g.pose().popMatrix();
				if (active) {
					Render2D.outline(g, hud.getX(vw()) - 4, y - 4, w + 8, hud.getScaledHeight() + 8, 10, 1, ColorUtil.withAlpha(Theme.accent(), 0x90));
				}
			} else {
				float cx = x + 16 + Fonts.width(name, 13, false) + 14;
				Render2D.circle(g, cx, ly + LABEL_H / 2f - 2, 7, 0x40FFFFFF);
				Icons.plus(g, cx, ly + LABEL_H / 2f - 2, 0xFF1A1A20);
			}
		}

		// grid / free switch, top left (07:00)
		float sx = 24;
		float sy = 26;
		String gridLabel = Lang.t("Grid");
		String freeLabel = Lang.t("Free");
		float gw = Fonts.width(gridLabel, 12, false) + 34;
		float fw = Fonts.width(freeLabel, 12, false) + 34;
		Render2D.rect(g, sx, sy, gw + fw + 8, 32, 16, 0xE618181F);
		Render2D.rect(g, sx + 4 + (gridMode ? 0 : gw), sy + 4, gridMode ? gw : fw, 24, 12, Theme.accent());
		Icons.grid(g, sx + 4 + 15, sy + 16, gridMode ? Theme.TEXT : Theme.ICON);
		Fonts.draw(g, gridLabel, sx + 4 + 26, sy + 10, 12, gridMode ? Theme.TEXT : Theme.TEXT_2, false);
		Render2D.outline(g, sx + 4 + gw + 10, sy + 11, 10, 10, 2, 1.2f, gridMode ? Theme.ICON : Theme.TEXT);
		Fonts.draw(g, freeLabel, sx + 4 + gw + 26, sy + 10, 12, gridMode ? Theme.TEXT_2 : Theme.TEXT, false);

		// hint pill at the bottom centre
		String hint = Lang.t("Hold ALT for free movement");
		float hw = Fonts.width(hint, 12, false) + 28;
		Render2D.rect(g, vw() / 2f - hw / 2f, vh() - 100, hw, 28, 14, 0xD918181F);
		Fonts.drawCentered(g, hint, vw() / 2f, vh() - 100 + 8, 12, 0xE6FFFFFF, false);
		g.pose().popMatrix();

		if (popup.isOpen()) {
			float s = ClickGuiScreen.scale();
			g.pose().pushMatrix();
			g.pose().scale(s, s);
			popup.draw(g, mouseX / s, mouseY / s, 1f);
			g.pose().popMatrix();
		}
	}

	/** Top of an element's label above it, or -1 when there is no room above. */
	private float labelY(HudModule hud) {
		float ly = hud.getY(vh()) - LABEL_H + 2;
		return ly < 2 ? -1 : ly;
	}

	/** Left edge of an element's label: the element's left, pulled in so the whole label stays on screen. */
	private float labelX(HudModule hud) {
		float lw = 16 + Fonts.width(Lang.name(hud), 13, false) + 24;
		return Math.max(4, Math.min(hud.getX(vw()), vw() - lw - 4));
	}

	private boolean onGridSwitch(float mx, float my) {
		return mx >= 24 && mx <= 24 + 200 && my >= 26 && my <= 58;
	}

	private @Nullable HudModule elementAt(float mx, float my) {
		HudModule found = null;
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m instanceof HudModule hud && hud.isEnabled()) {
				float x = hud.getX(vw());
				float y = hud.getY(vh());
				if (mx >= x - 4 && mx <= x + hud.getScaledWidth() + 4 && my >= y - LABEL_H && my <= y + hud.getScaledHeight() + 4) {
					found = hud;
				}
			}
		}
		return found;
	}

	/** Label "x" / "+" button hit test for a module (enabled or not). */
	private boolean onLabelButton(HudModule hud, float mx, float my) {
		float x = labelX(hud);
		float y = hud.getY(vh());
		float ly = labelY(hud);
		if (ly < 0) {
			x = Math.min(hud.getX(vw()) + hud.getScaledWidth() + 10, vw() - (40 + Fonts.width(Lang.name(hud), 13, false)) - 4);
			ly = y + hud.getScaledHeight() / 2f - LABEL_H / 2f + 2;
		}
		float nameEnd = x + 16 + Fonts.width(Lang.name(hud), 13, false) + 14;
		float cx = hud.isEnabled() && x < hud.getX(vw()) + hud.getScaledWidth() ? Math.max(nameEnd, hud.getX(vw()) + hud.getScaledWidth() - 6) : nameEnd;
		return Math.hypot(mx - cx, my - (ly + LABEL_H / 2f - 2)) <= 9;
	}

	/** Opens a HUD element's settings popup next to it (used by right click and the in-game test). */
	public void openSettings(HudModule hud) {
		float s = ClickGuiScreen.scale();
		float k = k();
		float x = hud.getX(vw()) * k / s;
		float y = hud.getY(vh()) * k / s;
		float w = hud.getScaledWidth() * k / s;
		boolean right = x + w + 260 < areaW();
		popup.openAt(hud, x, y, w + 30, right);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (popup.isOpen()) {
			float s = ClickGuiScreen.scale();
			if (!popup.mouseClicked((float) event.x() / s, (float) event.y() / s, event.button())) {
				popup.close();
			}
			return true;
		}
		float mx = (float) event.x() / k();
		float my = (float) event.y() / k();
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (onGridSwitch(mx, my)) {
				gridMode = !gridMode;
				return true;
			}
			for (Module m : VisualClient.get().modules().getModules()) {
				if (m instanceof HudModule hud && onLabelButton(hud, mx, my)) {
					hud.toggle();
					return true;
				}
			}
		}
		HudModule hud = elementAt(mx, my);
		if (hud == null) {
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			openSettings(hud);
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			dragging = hud;
			offX = mx - hud.getX(vw());
			offY = my - hud.getY(vh());
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (popup.isOpen()) {
			float s = ClickGuiScreen.scale();
			popup.mouseDragged((float) event.x() / s, (float) event.y() / s);
			return true;
		}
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
		if (gridMode && !event.hasAltDown() && !minecraft.hasAltDown()) {
			float[] sx = snap(x, w, snapTargets(true));
			x = sx[0];
			if (sx[1] >= 0) {
				guideX = sx[1];
			}
			float[] sy = snap(y, h, snapTargets(false));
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
	public static float[] snap(float pos, float size, float[] targets) {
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
		popup.mouseReleased();
		dragging = null;
		guideX = null;
		guideY = null;
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (popup.isOpen()) {
			popup.scroll(scrollY);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (popup.keyPressed(event.key())) {
			return true;
		}
		if (event.key() == InputConstants.KEY_ESCAPE) {
			if (popup.isOpen()) {
				popup.close();
			} else {
				onClose();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		VisualClient.get().saveConfig();
		minecraft.gui.setScreen(parent instanceof ClickGuiScreen ? new ClickGuiScreen() : parent);
	}

	public boolean isGridMode() {
		return gridMode;
	}

	public static void setGridMode(boolean grid) {
		gridMode = grid;
	}

	public boolean isPopupOpen() {
		return popup.isOpen();
	}

	public @Nullable Float guideX() {
		return guideX;
	}

	public @Nullable Float guideY() {
		return guideY;
	}

	/** Element rectangle {x, y, w, h} in GUI units. */
	public float[] elementBoundsGui(HudModule hud) {
		float k = k();
		return new float[]{hud.getX(vw()) * k, hud.getY(vh()) * k, hud.getScaledWidth() * k, hud.getScaledHeight() * k};
	}

	/** Label rectangle {x, y, w, h} in GUI units. */
	public float[] labelBoundsGui(HudModule hud) {
		float k = k();
		float y = hud.getY(vh());
		float w = hud.getScaledWidth();
		float lw = 16 + Fonts.width(Lang.name(hud), 13, false) + 24;
		float x = labelX(hud);
		float ly = labelY(hud);
		if (ly < 0) {
			x = Math.min(hud.getX(vw()) + w + 10, vw() - (40 + Fonts.width(Lang.name(hud), 13, false)) - 4);
			ly = y + hud.getScaledHeight() / 2f - LABEL_H / 2f + 2;
		}
		return new float[]{x * k, ly * k, lw * k, LABEL_H * k};
	}

	/** Centre {x, y} of the element's label "x" / "+" toggle button in GUI units. */
	public float[] labelButtonCenterGui(HudModule hud) {
		float k = k();
		float x = labelX(hud);
		float y = hud.getY(vh());
		float ly = labelY(hud);
		if (ly < 0) {
			x = Math.min(hud.getX(vw()) + hud.getScaledWidth() + 10, vw() - (40 + Fonts.width(Lang.name(hud), 13, false)) - 4);
			ly = y + hud.getScaledHeight() / 2f - LABEL_H / 2f + 2;
		}
		float nameEnd = x + 16 + Fonts.width(Lang.name(hud), 13, false) + 14;
		float cx = hud.isEnabled() && x < hud.getX(vw()) + hud.getScaledWidth() ? Math.max(nameEnd, hud.getX(vw()) + hud.getScaledWidth() - 6) : nameEnd;
		return new float[]{cx * k, (ly + LABEL_H / 2f - 2) * k};
	}

	/** Grid/Free switch rectangle {x, y, w, h} in GUI units. */
	public float[] gridSwitchBoundsGui() {
		float k = k();
		float gw = Fonts.width(Lang.t("Grid"), 12, false) + 34;
		float fw = Fonts.width(Lang.t("Free"), 12, false) + 34;
		return new float[]{24 * k, 26 * k, (gw + fw + 8) * k, 32 * k};
	}

	/** Settings popup rectangle {x, y, w, h} in GUI units, or null when closed. */
	public float[] popupBoundsGui() {
		return popup.boundsGui(ClickGuiScreen.scale());
	}

	/** Settings popup row rectangle {x, y, w, h} in GUI units, or null when closed/hidden. */
	public float[] popupRowBoundsGui(String settingName) {
		return popup.rowBoundsGui(settingName, ClickGuiScreen.scale());
	}

	public java.util.List<float[]> allPopupRowBoundsGui() {
		return popup.allRowBoundsGui(ClickGuiScreen.scale());
	}
}
