package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

/** Fine-grained dynamic FOV modifier control: overall scaling plus per-source toggles. */
public class CustomFov extends Module {
	private static final String SPRINT_MODIFIER_PATH = "sprinting";
	private static final String SPEED_EFFECT_PATH = "effect.speed";
	private static final String SLOWNESS_EFFECT_PATH = "effect.slowness";

	public final NumberSetting scale = add(new NumberSetting("FOV Scale", 100, 0, 150, 5, "%"));
	public final BoolSetting sprintFov = add(new BoolSetting("Sprint FOV", true));
	public final BoolSetting speedFov = add(new BoolSetting("Speed Potion FOV", true));
	public final BoolSetting bowFov = add(new BoolSetting("Bow FOV", true));
	public final BoolSetting flyingFov = add(new BoolSetting("Flying FOV", true));

	private Identifier sprintId;
	private Identifier speedEffectId;
	private Identifier slownessEffectId;

	public CustomFov() {
		super("Dynamic FOV", "Scales and filters sprint, potion, and bow FOV changes", Category.VISUALS);
	}

	/** Computes the modified FOV factor for {@link AbstractClientPlayer#getFieldOfViewModifier(boolean, float)}. */
	public float computeForPlayer(AbstractClientPlayer player, boolean firstPerson, float vanillaEffectScale) {
		if (player.isUsingItem() && !player.getUseItem().is(Items.BOW) && firstPerson && player.isScoping()) {
			return 0.1f;
		}

		float walkingSpeed = player.getAbilities().getWalkingSpeed();
		float effectiveSpeedRatio = 1.0f;
		if (walkingSpeed != 0.0f) {
			double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
			if (attr != null) {
				ensureModifierIds();
				if (!sprintFov.isEnabled()) {
					speed = stripTotalMultiplier(speed, attr.getModifier(sprintId));
				}
				if (!speedFov.isEnabled()) {
					speed = stripTotalMultiplier(speed, attr.getModifier(speedEffectId));
					speed = stripTotalMultiplier(speed, attr.getModifier(slownessEffectId));
				}
			}
			effectiveSpeedRatio = (float) (speed / walkingSpeed);
		}

		boolean usingBow = player.isUsingItem() && player.getUseItem().is(Items.BOW);
		return computeModifier(
				player.getAbilities().flying,
				flyingFov.isEnabled(),
				effectiveSpeedRatio,
				usingBow,
				bowFov.isEnabled(),
				player.getTicksUsingItem(),
				vanillaEffectScale,
				scale.floatValue());
	}

	private void ensureModifierIds() {
		if (sprintId == null) {
			sprintId = Identifier.withDefaultNamespace(SPRINT_MODIFIER_PATH);
			speedEffectId = Identifier.withDefaultNamespace(SPEED_EFFECT_PATH);
			slownessEffectId = Identifier.withDefaultNamespace(SLOWNESS_EFFECT_PATH);
		}
	}

	private static double stripTotalMultiplier(double currentSpeed, AttributeModifier modifier) {
		if (modifier == null) {
			return currentSpeed;
		}
		return stripTotalMultiplier(currentSpeed, modifier.amount());
	}

	/** Pure math: undoes a single {@code ADD_MULTIPLIED_TOTAL} modifier from an attribute value. */
	public static double stripTotalMultiplier(double currentValue, double modifierAmount) {
		double factor = 1.0 + modifierAmount;
		if (factor <= 0.05) {
			return currentValue;
		}
		return currentValue / factor;
	}

	/**
	 * Pure FOV modifier calculation matching MC 26.3's {@code AbstractClientPlayer#getFieldOfViewModifier}:
	 * <ul>
	 * <li>{@code customScalePercent = 0} produces static {@code 1.0f}</li>
	 * <li>{@code customScalePercent = 100} matches vanilla scaling</li>
	 * <li>{@code customScalePercent = 150} amplifies FOV changes by 1.5x</li>
	 * </ul>
	 */
	public static float computeModifier(
			boolean flying,
			boolean allowFlyingFov,
			float effectiveSpeedRatio,
			boolean usingBow,
			boolean allowBowFov,
			int bowUseTicks,
			float vanillaEffectScale,
			float customScalePercent) {
		float f = 1.0f;
		if (flying && allowFlyingFov) {
			f *= 1.1f;
		}
		if (Float.isFinite(effectiveSpeedRatio) && effectiveSpeedRatio > 0.0f) {
			f *= (effectiveSpeedRatio + 1.0f) / 2.0f;
		}
		if (usingBow && allowBowFov) {
			float draw = Math.min(Math.max(0, bowUseTicks) / 20.0f, 1.0f);
			f *= 1.0f - draw * draw * 0.15f;
		}
		float combinedScale = Math.max(0.0f, vanillaEffectScale) * (Math.max(0.0f, customScalePercent) / 100.0f);
		float result = 1.0f + combinedScale * (f - 1.0f);
		return Math.max(0.1f, Math.min(2.0f, result));
	}
}
