package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Potions card (not shown expanded in the reference, built in the same style): header, rows with the vanilla effect
 * icon, name + level and an mm:ss timer; harmful effects and the last 10 s use the danger colour. Stable order.
 */
public class PotionHud extends HudModule {
	private final BoolSetting hideVanilla = add(new BoolSetting("Hide Vanilla", true));

	public PotionHud() {
		super("Potions", "Active effects with timers", 16 / 1920f, 56 / 1080f);
		setDescriptionRu("Активные эффекты с таймерами");
		setEnabled(true);
	}

	public boolean hidesVanilla() {
		return isEnabled() && hideVanilla.isEnabled();
	}

	@Override
	public boolean shouldDraw() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && !mc.player.getActiveEffects().isEmpty();
	}

	private record Row(Holder<MobEffect> effect, String name, String time, boolean harmful, boolean ending) {
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		List<Row> rows = new ArrayList<>();
		if (mc.player != null) {
			List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
			effects.sort(Comparator.comparing((MobEffectInstance e) -> e.getEffect().getRegisteredName()));
			for (MobEffectInstance e : effects) {
				boolean harmful = e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
				rows.add(new Row(e.getEffect(), name(e), formatTime(e), harmful, !e.isInfiniteDuration() && e.getDuration() <= 200));
			}
		}
		if (rows.isEmpty() && preview) {
			rows.add(new Row(MobEffects.SPEED, "Speed II", "01:30", false, false));
			rows.add(new Row(MobEffects.POISON, "Poison", "00:08", true, true));
		}
		float size = 13;
		float rowH = 26;
		float header = 30;
		float timeW = Fonts.width("00:00", size, false);
		float w = 200;
		for (Row r : rows) {
			w = Math.max(w, 38 + Fonts.width(r.name, size, false) + 16 + timeW + 12);
		}
		width = w;
		height = header + rows.size() * rowH + 6;

		Render2D.shadow(g, 0, 6, width, height, 10, 18, Theme.SHADOW);
		Render2D.rect(g, 0, 0, width, height, 10, Theme.hudPanel());
		Render2D.outline(g, 0, 0, width, height, 10, 1, Theme.BORDER_HUD);
		Render2D.circle(g, 16, header / 2f, 3.5f, Theme.accent());
		Fonts.draw(g, Lang.t("Potions"), 26, header / 2f - 6.5f, 13, Theme.TEXT, true);
		Render2D.rect(g, 10, header - 1, width - 20, 1, 0, 0x10FFFFFF);
		float y = header + 3;
		for (Row r : rows) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(r.effect), 12, (int) y + 4, 18, 18);
			Fonts.draw(g, r.name, 38, y + 7, size, Theme.TEXT, false);
			int timeColor = r.harmful || r.ending ? Theme.DANGER : Theme.TEXT_2;
			Fonts.drawRight(g, r.time, width - 12, y + 7, size, timeColor, false);
			y += rowH;
		}
	}

	private static String name(MobEffectInstance e) {
		String n = e.getEffect().value().getDisplayName().getString();
		int amp = e.getAmplifier();
		return amp <= 0 ? n : n + " " + roman(amp + 1);
	}

	static String roman(int n) {
		String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return n >= 0 && n < r.length ? r[n] : Integer.toString(n);
	}

	static String formatTime(MobEffectInstance e) {
		if (e.isInfiniteDuration()) {
			return "∞";
		}
		int secs = Math.max(0, e.getDuration() / 20);
		return String.format(Locale.ROOT, "%02d:%02d", Math.min(99, secs / 60), secs % 60);
	}
}
