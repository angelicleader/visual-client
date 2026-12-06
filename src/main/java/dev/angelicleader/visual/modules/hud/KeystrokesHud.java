package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.HudStyle;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Keystrokes as in the trailer (07:00 / 07:54): W / A S D / LMB RMB / space tiles (37x35 px, 4 px gaps) on the dark
 * card material; a pressed tile fills with accent and fades back. CPS only counts your own clicks for display.
 */
public class KeystrokesHud extends HudModule {
	private static final float K = 37;
	private static final float GAP = 4;
	private final BoolSetting mouse = add(new BoolSetting("Mouse Buttons", true));
	private final BoolSetting cps = add(new BoolSetting("CPS", false));
	private final BoolSetting space = add(new BoolSetting("Space", true));
	private final Map<String, Animation> anims = new HashMap<>();
	private final Deque<Long> leftClicks = new ArrayDeque<>();
	private final Deque<Long> rightClicks = new ArrayDeque<>();
	private boolean wasLeft;
	private boolean wasRight;

	public KeystrokesHud() {
		super("Keystrokes", "W A S D, mouse buttons and space", 290 / 1920f, 315 / 1080f);
		setDescriptionRu("W A S D, кнопки мыши и пробел");
		setNameRu("Клавиши");
	}

	private float pressed(String id, boolean down) {
		Animation a = anims.computeIfAbsent(id, k -> new Animation(0, 140, Easing.OUT_CUBIC));
		a.setDuration(down ? 60 : 220);
		a.animateTo(down ? 1 : 0);
		return a.getFloat();
	}

	private void tile(GuiGraphicsExtractor g, String id, String label, float x, float y, float w, float h, KeyMapping key, String sub) {
		float p = pressed(id, key.isDown());
		HudStyle.card(g, x, y, w, h, 6);
		if (p > 0.01f) {
			Render2D.rect(g, x, y, w, h, 6, ColorUtil.multiplyAlpha(Theme.accent(), p * 0.85f));
		}
		int c = ColorUtil.lerp(0xFFE6E6EC, 0xFFFFFFFF, p);
		if (label.equals("_")) {
			Render2D.rect(g, x + w / 2f - 11, y + h / 2f - 1, 22, 2.5f, 1.25f, c);
		} else if (sub != null) {
			Fonts.drawCentered(g, label, x + w / 2f, y + h / 2f - 11, 13, c, false);
			Fonts.drawCentered(g, sub, x + w / 2f, y + h / 2f + 3, 10, ColorUtil.multiplyAlpha(c, 0.7f), false);
		} else {
			Fonts.drawCentered(g, label, x + w / 2f, y + h / 2f - 6.5f, 13, c, false);
		}
	}

	private static int count(Deque<Long> q, long now) {
		while (!q.isEmpty() && now - q.peekFirst() > 1000) {
			q.pollFirst();
		}
		return q.size();
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		boolean l = mc.options.keyAttack.isDown();
		boolean r = mc.options.keyUse.isDown();
		if (l && !wasLeft) {
			leftClicks.addLast(now);
		}
		if (r && !wasRight) {
			rightClicks.addLast(now);
		}
		wasLeft = l;
		wasRight = r;
		float row = K + GAP;
		float total = 3 * K + 2 * GAP;
		tile(g, "w", "W", K + GAP, 0, K, K, mc.options.keyUp, null);
		tile(g, "a", "A", 0, row, K, K, mc.options.keyLeft, null);
		tile(g, "s", "S", K + GAP, row, K, K, mc.options.keyDown, null);
		tile(g, "d", "D", 2 * row, row, K, K, mc.options.keyRight, null);
		float y = 2 * row;
		if (mouse.isEnabled()) {
			float mw = (total - GAP) / 2f;
			tile(g, "lmb", "LMB", 0, y, mw, K, mc.options.keyAttack, cps.isEnabled() ? count(leftClicks, now) + " CPS" : null);
			tile(g, "rmb", "RMB", mw + GAP, y, mw, K, mc.options.keyUse, cps.isEnabled() ? count(rightClicks, now) + " CPS" : null);
			y += row;
		}
		if (space.isEnabled()) {
			tile(g, "space", "_", 0, y, total, 22, mc.options.keyJump, null);
			y += 22 + GAP;
		}
		width = total;
		height = y - GAP;
	}
}
