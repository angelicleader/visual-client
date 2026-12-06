package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.ListCard;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Potions card as on the official 1080p screenshot: flask + "Эффекты", rows with the effect's colour bar, its icon,
 * name + level and a compact timer ("3s", "1m4s"). Stable order.
 */
public class PotionHud extends HudModule {
	private final BoolSetting hideVanilla = add(new BoolSetting("Hide Vanilla", true));

	public PotionHud() {
		super("Potions", "Active effects with timers", 43 / 1920f, 230 / 1080f);
		setDescriptionRu("Активные эффекты с таймерами");
		setNameRu("Эффекты");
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

	private static ListCard.Row row(Holder<MobEffect> effect, String name, String time) {
		return new ListCard.Row(effect.value().getColor(), (g, p) -> g.blitSprite(RenderPipelines.GUI_TEXTURED,
				Hud.getMobEffectSprite(effect), (int) p[0], (int) p[1], 13, 13), name, time, false);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		List<ListCard.Row> rows = new ArrayList<>();
		if (mc.player != null) {
			List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
			effects.sort(Comparator.comparing((MobEffectInstance e) -> e.getEffect().getRegisteredName()));
			for (MobEffectInstance e : effects) {
				rows.add(row(e.getEffect(), name(e), ListCard.compactTime(e.getDuration(), e.isInfiniteDuration())));
			}
		}
		if (rows.isEmpty() && preview) {
			rows.add(row(MobEffects.SPEED, MobEffects.SPEED.value().getDisplayName().getString() + " II", "1m4s"));
			rows.add(row(MobEffects.FIRE_RESISTANCE, MobEffects.FIRE_RESISTANCE.value().getDisplayName().getString(), "3s"));
		}
		String title = Lang.t("Potions");
		width = ListCard.width(title, rows, 163);
		height = ListCard.height(rows);
		ListCard.draw(g, width, height, (gg, p) -> Icons.flask(gg, p[0], p[1], Theme.accent2()), title, rows);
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
}
