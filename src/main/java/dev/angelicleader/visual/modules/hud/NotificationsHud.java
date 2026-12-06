package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.notification.NotificationManager;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** Toast plates at the top centre (reference 09:03, 09:49, 15:36): icon, title, body, thin lifetime bar. */
public class NotificationsHud extends HudModule {
	private static final float H = 52;
	private static final float GAP = 8;

	public NotificationsHud() {
		super("Notifications", "Toasts for module toggles and events", 0.5f, 96 / 1080f);
		setDescriptionRu("Уведомления сверху по центру");
		setEnabled(true);
	}

	@Override
	public boolean shouldDraw() {
		return !VisualClient.get().notifications().getActive().isEmpty();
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
		float w = Math.max(Fonts.width(n.title(), 14, true), Fonts.width(n.text(), 12, false)) + 54 + 18;
		return Math.max(240, Math.min(360, w));
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		NotificationManager nm = VisualClient.get().notifications();
		List<Notification> list = nm.getActive();
		long now = nm.now();
		if (list.isEmpty() && preview) {
			Notification n = new Notification("Target HUD", "Включён", Notification.Type.SUCCESS, now - 500, 2800);
			width = widthOf(n);
			height = H;
			drawOne(g, n, now, 0, 1, width);
			return;
		}
		float w = 240;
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
			float nw = widthOf(n);
			drawOne(g, n, now, y - (1 - a) * 10, a, nw);
			y += (H + GAP) * a;
		}
		height = Math.max(H, y - GAP);
	}

	private void drawOne(GuiGraphicsExtractor g, Notification n, long now, float y, float a, float w) {
		if (a <= 0.01f) {
			return;
		}
		float x = (width - w) / 2f;
		int typeColor = switch (n.type()) {
			case SUCCESS -> Theme.SUCCESS;
			case WARNING -> 0xFFFFC14D;
			case ERROR -> Theme.DANGER;
			case INFO -> Theme.accent();
		};
		Render2D.shadow(g, x, y + 6, w, H, 12, 20, ColorUtil.multiplyAlpha(Theme.SHADOW, a));
		Render2D.rect(g, x, y, w, H, 12, ColorUtil.multiplyAlpha(Theme.HUD, a));
		Render2D.outline(g, x, y, w, H, 12, 1, ColorUtil.multiplyAlpha(Theme.BORDER_HUD, a));
		Render2D.circle(g, x + 27, y + H / 2f, 13, ColorUtil.multiplyAlpha(ColorUtil.withAlpha(typeColor, 0x30), a));
		if (n.type() == Notification.Type.ERROR) {
			Icons.close(g, x + 27, y + H / 2f, ColorUtil.multiplyAlpha(typeColor, a));
		} else {
			Icons.check(g, x + 27, y + H / 2f, ColorUtil.multiplyAlpha(typeColor, a));
		}
		Fonts.draw(g, Fonts.trim(n.title(), 14, true, w - 72), x + 50, y + 10, 14, ColorUtil.multiplyAlpha(Theme.TEXT, a), true);
		Fonts.draw(g, Fonts.trim(n.text(), 12, false, w - 72), x + 50, y + 28, 12, ColorUtil.multiplyAlpha(Theme.TEXT_2, a), false);
		float p = 1f - n.progress(now);
		Render2D.rect(g, x + 14, y + H - 4, (w - 28) * p, 2, 1, ColorUtil.multiplyAlpha(ColorUtil.withAlpha(typeColor, 0xC0), a));
	}
}
