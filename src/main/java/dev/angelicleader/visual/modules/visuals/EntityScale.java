package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Cosmetic client-side visual scaling for your own character, players or all living entities. */
public class EntityScale extends Module {
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.4, 2.0, 0.05, "x"));
	public final ModeSetting targetMode = add(new ModeSetting("Target Mode", "Self Only", "Self Only", "Players", "All Living"));
	public final BoolSetting affectBabies = add(new BoolSetting("Affect Babies", true)
			.visibleWhen(() -> targetMode.is("All Living")));

	public EntityScale() {
		super("Entity Scale", "Cosmetic client-side scaling for players and mobs", Category.VISUALS);
	}

	public float scaleFactor() {
		return scale.floatValue();
	}

	/** Pure-Java target matcher for unit tests and renderer checks. */
	public boolean matchesTarget(boolean isSelf, boolean isPlayer, boolean isBaby) {
		return switch (targetMode.get()) {
			case "Self Only" -> isSelf;
			case "Players" -> isPlayer;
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
		boolean isPlayer = entity instanceof Player;
		return matchesTarget(isSelf, isPlayer, entity.isBaby());
	}
}
