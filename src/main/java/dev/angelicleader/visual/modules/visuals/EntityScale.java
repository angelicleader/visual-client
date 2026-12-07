package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Cosmetic client-side visual scaling for your own character, players, mobs or all living entities. */
public class EntityScale extends Module {
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.4, 2.0, 0.05, "x"));
	public final ModeSetting targetMode = add(new ModeSetting("Target Mode", "Self Only", "Self Only", "Players", "Hostiles", "Passives", "All Living"));
	public final BoolSetting includeSelf = add(new BoolSetting("Include Self", true)
			.visibleWhen(() -> targetMode.is("Players") || targetMode.is("All Living")));
	public final BoolSetting separateSelf = add(new BoolSetting("Separate Self Scale", false)
			.visibleWhen(() -> !targetMode.is("Self Only") && includeSelf.isEnabled()));
	public final NumberSetting selfScale = add(new NumberSetting("Self Scale", 1.0, 0.4, 2.0, 0.05, "x")
			.visibleWhen(() -> !targetMode.is("Self Only") && includeSelf.isEnabled() && separateSelf.isEnabled()));
	public final BoolSetting affectBabies = add(new BoolSetting("Affect Babies", true)
			.visibleWhen(() -> targetMode.is("All Living") || targetMode.is("Passives") || targetMode.is("Hostiles")));
	public final BoolSetting customBabyScale = add(new BoolSetting("Custom Baby Scale", false)
			.visibleWhen(() -> (targetMode.is("All Living") || targetMode.is("Passives") || targetMode.is("Hostiles")) && affectBabies.isEnabled()));
	public final NumberSetting babyScale = add(new NumberSetting("Baby Scale", 0.7, 0.3, 1.5, 0.05, "x")
			.visibleWhen(() -> (targetMode.is("All Living") || targetMode.is("Passives") || targetMode.is("Hostiles"))
					&& affectBabies.isEnabled() && customBabyScale.isEnabled()));
	public final BoolSetting breathingPulse = add(new BoolSetting("Breathing Pulse", false));
	public final NumberSetting pulseAmount = add(new NumberSetting("Pulse Amount", 10, 2, 35, 1, "%")
			.visibleWhen(breathingPulse::isEnabled));
	public final NumberSetting pulseSpeed = add(new NumberSetting("Pulse Speed", 1.5, 0.3, 5.0, 0.1, "x")
			.visibleWhen(breathingPulse::isEnabled));
	public final NumberSetting maxRange = add(new NumberSetting("Max Range", 64, 8, 128, 8, "m")
			.visibleWhen(() -> !targetMode.is("Self Only")));

	public EntityScale() {
		super("Entity Scale", "Cosmetic client-side scaling for players and mobs", Category.VISUALS);
	}

	public float scaleFactor() {
		return scale.floatValue();
	}

	/** Pure-Java effective scale factor for an entity with optional breathing pulse animation. */
	public float scaleFactorFor(boolean isSelf, boolean isBaby, long nowMs) {
		float base = isSelf && separateSelf.isEnabled() && !targetMode.is("Self Only")
				? selfScale.floatValue()
				: (isBaby && customBabyScale.isEnabled() ? babyScale.floatValue() : scale.floatValue());
		if (!breathingPulse.isEnabled()) {
			return base;
		}
		float amp = pulseAmount.floatValue() / 100.0f;
		float wave = (float) Math.sin(nowMs * 0.003 * pulseSpeed.get());
		return Math.max(0.15f, base * (1.0f + wave * amp));
	}

	public float scaleFactorFor(LivingEntity entity) {
		Minecraft mc = Minecraft.getInstance();
		boolean isSelf = mc != null && entity == mc.player;
		return scaleFactorFor(isSelf, entity != null && entity.isBaby(), System.currentTimeMillis());
	}

	/** Pure-Java target matcher for unit tests and renderer checks. */
	public boolean matchesTarget(boolean isSelf, boolean isPlayer, boolean isBaby) {
		return matchesTarget(isSelf, isPlayer, false, isBaby);
	}

	/** Extended target matcher supporting hostile/passive filtering and Include Self toggle. */
	public boolean matchesTarget(boolean isSelf, boolean isPlayer, boolean isHostile, boolean isBaby) {
		if (isSelf && (targetMode.is("Players") || targetMode.is("All Living")) && !includeSelf.isEnabled()) {
			return false;
		}
		return switch (targetMode.get()) {
			case "Self Only" -> isSelf;
			case "Players" -> isPlayer;
			case "Hostiles" -> isHostile && (!isBaby || affectBabies.isEnabled());
			case "Passives" -> !isPlayer && !isHostile && (!isBaby || affectBabies.isEnabled());
			case "All Living" -> !isBaby || affectBabies.isEnabled();
			default -> false;
		};
	}

	public boolean shouldScale(LivingEntity entity) {
		if (entity == null) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean isSelf = mc != null && entity == mc.player;
		if (!isSelf && mc != null && mc.player != null && !targetMode.is("Self Only")) {
			double max = maxRange.get();
			if (entity.distanceToSqr(mc.player) > max * max) {
				return false;
			}
		}
		boolean isPlayer = entity instanceof Player;
		boolean isHostile = entity instanceof Enemy;
		return matchesTarget(isSelf, isPlayer, isHostile, entity.isBaby());
	}
}
