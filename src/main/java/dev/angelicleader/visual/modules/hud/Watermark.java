package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.HudStyle;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * Top-centre info pill as in the trailer (07:00 / 09:50, 1080p): 42 px capsule at y = 17 with the pulse mark, your
 * head, nickname, ping ("0 ms") and FPS. It steps aside (fades) while a notification toast takes the same spot.
 */
public class Watermark extends HudModule {
	private static final float H = 42;
	private final BoolSetting showName = add(new BoolSetting("Nickname", true));
	private final BoolSetting showFps = add(new BoolSetting("FPS", true));
	private final BoolSetting showPing = add(new BoolSetting("Ping", true));
	private final Animation visible = new Animation(1, 160, Easing.OUT_CUBIC);

	public Watermark() {
		super("Watermark", "Nickname, ping and FPS", 0.5f, 17 / 1080f);
		setDescriptionRu("Ник, пинг и FPS");
		setNameRu("Ватермарка");
		setEnabled(true);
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

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		NotificationsHud nh = VisualClient.get().modules().get(NotificationsHud.class);
		boolean covered = !preview && nh != null && nh.isEnabled() && nh.sharesSpotWith(this)
				&& !VisualClient.get().notifications().getActive().isEmpty();
		visible.animateTo(covered ? 0 : 1);
		float a = visible.getFloat();
		float size = 14;
		String name = showName.isEnabled() && mc.player != null
				? VisualClient.get().modules().get(NameProtect.class).apply(mc.player.getGameProfile().name()) : null;
		String[] ping = showPing.isEnabled() ? ping(mc) : null;
		String fps = showFps.isEnabled() ? Integer.toString(mc.getFps()) : null;
		float x = 50;
		float w = x;
		if (name != null) {
			w += 22 + Fonts.width(name, size, false) + 18;
		}
		if (ping != null) {
			w += Fonts.width(ping[0], size, false) + 3 + Fonts.width(ping[1], 12, false) + 18;
		}
		if (fps != null) {
			// reserve 3 digits so the pill does not jitter
			w += Math.max(Fonts.width("000", size, false), Fonts.width(fps, size, false)) + 3 + Fonts.width("FPS", 12, false) + 18;
		}
		width = w;
		height = H;
		if (a <= 0.01f) {
			return;
		}
		HudStyle.card(g, 0, 0, width, H, H / 2f, a);
		Icons.pulse(g, 25, H / 2f, 18, ColorUtil.multiplyAlpha(Theme.accent(), a));
		float ty = H / 2f - size / 2f;
		int white = ColorUtil.multiplyAlpha(Theme.TEXT, a);
		int grey = ColorUtil.multiplyAlpha(0xFFB9B9C4, a);
		if (name != null) {
			if (mc.player != null && a > 0.5f) {
				g.pose().pushMatrix();
				g.pose().translate(x, H / 2f - 8);
				g.pose().scale(2, 2);
				PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), 0, 0, 8);
				g.pose().popMatrix();
			}
			x += 22;
			Fonts.draw(g, name, x, ty, size, white, false);
			x += Fonts.width(name, size, false) + 18;
		}
		if (ping != null) {
			Fonts.draw(g, ping[0], x, ty, size, white, false);
			x += Fonts.width(ping[0], size, false) + 3;
			Fonts.draw(g, ping[1], x, ty + 1.5f, 12, grey, false);
			x += Fonts.width(ping[1], 12, false) + 18;
		}
		if (fps != null) {
			Fonts.draw(g, fps, x, ty, size, white, false);
			x += Fonts.width(fps, size, false) + 3;
			Fonts.draw(g, "FPS", x, ty + 1.5f, 12, grey, false);
		}
	}

	/** {value, unit}; singleplayer has no network latency: "0 ms" like the reference shows on a local world. */
	private static String[] ping(Minecraft mc) {
		if (mc.hasSingleplayerServer()) {
			return new String[]{"0", "ms"};
		}
		if (mc.getConnection() != null && mc.player != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info != null) {
				return new String[]{Integer.toString(info.getLatency()), "ms"};
			}
		}
		return new String[]{"—", "ms"};
	}
}
