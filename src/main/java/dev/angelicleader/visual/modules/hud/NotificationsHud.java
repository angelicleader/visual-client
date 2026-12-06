package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.HudStyle;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.notification.NotificationManager;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * Toasts at the top centre, as in the trailer (09:07 "Вы в группе", 09:52 "Откат сохранён"; 1080p): a 310 px wide,
 * 62 px high dark rounded plate under the watermark pill (the reference shows it at the very top, y = 16, where its
 * watermark was hidden) over the blurred frame, a small check / bell / cross icon at the left,
 * white title and a dim second line. No lifetime bar. Slides down and fades in, fades out.
 */
public class NotificationsHud extends HudModule {
	private static final float H = 62;
	private static final float GAP = 8;

	public NotificationsHud() {
		super("Notifications", "Toasts for module toggles and events", 0.5f, 88 / 1080f);
		setDescriptionRu("Уведомления сверху по центру");
		setNameRu("Уведомления");
		setEnabled(true);
	}

	@Override
	public boolean shouldDraw() {
		return !VisualClient.get().notifications().getActive().isEmpty();
	}

	/** True when this element and the other one start at the same spot (the default top-centre place). */
	public boolean sharesSpotWith(HudModule other) {
		return Math.abs(posX.get() - other.posX.get()) < 0.02 && Math.abs(posY.get() - other.posY.get()) < 0.03;
	}

	/** Anchored by its horizontal centre. */
	@Override
	public float getX(int screenW) {
		return Math.max(0, Math.min(screenW - getScaledWidth(), (float) (posX.get() * screenW) - getScaledWidth() / 2f));
	}

	@Override
	public void setPosition(float x, float y, int screenW, int screenH) {
		super.setPosition(x, y, screenW, screenH);
		posX.set(Math.max(0, Math.min(1.0, (x + getScaledWidth() / 2f) / (double) screenW)));
	}

	private static float widthOf(Notification n) {
		float w = Math.max(Fonts.width(n.title(), 14, false), Fonts.width(n.text(), 12, false)) + 46 + 24;
		return Math.max(310, Math.min(420, w));
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		NotificationManager nm = VisualClient.get().notifications();
		List<Notification> list = nm.getActive();
		long now = nm.now();
		if (list.isEmpty() && preview) {
			Notification n = new Notification(dev.angelicleader.visual.gui.Lang.t("Notifications"),
					dev.angelicleader.visual.gui.Lang.russian() ? "Пример уведомления" : "Sample toast", Notification.Type.SUCCESS, now - 500, 2800);
			width = widthOf(n);
			height = H;
			drawOne(g, n, 0, 1, width);
			return;
		}
		float w = 310;
		for (Notification n : list) {
			w = Math.max(w, widthOf(n));
		}
		width = w;
		float y = 0;
		for (int i = list.size() - 1; i >= 0; i--) {
			Notification n = list.get(i);
			float in = (float) Easing.OUT_CUBIC.apply(n.age(now) / 180.0);
			float out = n.isExpired(now) ? 1f - (float) Easing.OUT_CUBIC.apply((n.age(now) - n.durationMs()) / (double) NotificationManager.EXIT_MS) : 1f;
			float a = Math.max(0, Math.min(in, out));
			drawOne(g, n, y - (1 - a) * 12, a, widthOf(n));
			y += (H + GAP) * a;
		}
		height = Math.max(H, y - GAP);
	}

	private void drawOne(GuiGraphicsExtractor g, Notification n, float y, float a, float w) {
		if (a <= 0.01f) {
			return;
		}
		float x = (width - w) / 2f;
		HudStyle.card(g, x, y, w, H, 12, a);
		float iy = y + 24;
		switch (n.type()) {
			case SUCCESS -> Icons.check(g, x + 26, iy, ColorUtil.multiplyAlpha(Theme.SUCCESS, a));
			case ERROR -> Icons.close(g, x + 26, iy, ColorUtil.multiplyAlpha(Theme.DANGER, a));
			case WARNING -> Icons.bell(g, x + 26, iy, 0.9f, ColorUtil.multiplyAlpha(0xFFFFC14D, a));
			case INFO -> Icons.bell(g, x + 26, iy, 0.9f, ColorUtil.multiplyAlpha(Theme.accent(), a));
		}
		Fonts.draw(g, Fonts.trim(n.title(), 14, false, w - 70), x + 46, y + 17, 14, ColorUtil.multiplyAlpha(Theme.TEXT, a), false);
		Fonts.draw(g, Fonts.trim(n.text(), 12, false, w - 70), x + 46, y + 37, 12, ColorUtil.multiplyAlpha(0xFF7D7F8E, a), false);
	}
}
