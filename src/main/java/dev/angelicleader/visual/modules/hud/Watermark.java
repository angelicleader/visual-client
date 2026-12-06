package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.ArrayList;
import java.util.List;

/** Minimal rounded info plate, top-left: mark, client name | nickname | FPS | ping ("SP" in singleplayer). */
public class Watermark extends HudModule {
	private final BoolSetting showName = add(new BoolSetting("Nickname", true));
	private final BoolSetting showFps = add(new BoolSetting("FPS", true));
	private final BoolSetting showPing = add(new BoolSetting("Ping", true));

	public Watermark() {
		super("Watermark", "Client name, nickname, ping and FPS", 16 / 1920f, 16 / 1080f);
		setDescriptionRu("Название клиента, ник, пинг и FPS");
		setEnabled(true);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		float size = 13;
		float h = 30;
		List<String> segments = new ArrayList<>();
		if (showName.isEnabled() && mc.player != null) {
			segments.add(VisualClient.get().modules().get(NameProtect.class).apply(mc.player.getGameProfile().name()));
		}
		if (showFps.isEnabled()) {
			segments.add(mc.getFps() + " FPS");
		}
		if (showPing.isEnabled()) {
			segments.add(ping(mc));
		}
		String brand = VisualClient.NAME;
		float brandW = Fonts.width(brand, size, true);
		float x = 34;
		float total = x + brandW;
		for (String s : segments) {
			total += 19 + Fonts.width(s, size, false);
		}
		width = total + 12;
		height = h;

		Render2D.shadow(g, 0, 4, width, h, 8, 14, Theme.SHADOW);
		Render2D.rect(g, 0, 0, width, h, 8, Theme.hudPanel());
		Render2D.outline(g, 0, 0, width, h, 8, 1, Theme.BORDER_HUD);
		Icons.pulse(g, 18, h / 2f, 15, Theme.accent());
		float ty = (h - size) / 2f + 0.5f;
		Fonts.draw(g, brand, x, ty, size, Theme.brand(), true);
		x += brandW;
		for (String s : segments) {
			Render2D.rect(g, x + 9, 9, 1, h - 18, 0, 0x30FFFFFF);
			x += 19;
			Fonts.draw(g, s, x, ty, size, Theme.TEXT_2, false);
			x += Fonts.width(s, size, false);
		}
	}

	private static String ping(Minecraft mc) {
		if (mc.hasSingleplayerServer()) {
			return "SP";
		}
		if (mc.getConnection() != null && mc.player != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info != null) {
				return info.getLatency() + " ms";
			}
		}
		return "— ms";
	}
}
