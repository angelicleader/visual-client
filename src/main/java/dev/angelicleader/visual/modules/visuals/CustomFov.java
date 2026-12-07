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
	public final NumberSetting sprintStrength = add(new NumberSetting("Sprint Boost", 100, 0, 200, 5, "%")
			.visibleWhen(sprintFov::isEnabled));
	public final BoolSetting speedFov = add(new BoolSetting("Speed Potion FOV", true));
	public final BoolSetting slownessFov = add(new BoolSetting("Slowness FOV", true));
	public final BoolSetting bowFov = add(new BoolSetting("Bow FOV", true));
	public final NumberSetting bowStrength = add(new NumberSetting("Bow Zoom", 100, 0, 200, 5, "%")
			.visibleWhen(bowFov::isEnabled));
	public final BoolSetting flyingFov = add(new BoolSetting("Flying FOV", true));
	public final NumberSetting flyingStrength = add(new NumberSetting("Flying Boost", 100, 0, 200, 5, "%")
			.visibleWhen(flyingFov::isEnabled));
	public final BoolSetting spyglassOverride = add(new BoolSetting("Spyglass Factor", false));
	public final NumberSetting spyglassFactor = add(new NumberSetting("Spyglass FOV", 10, 5, 50, 1, "%")
			.visibleWhen(spyglassOverride::isEnabled));
	public final BoolSetting smoothFov = add(new BoolSetting("Smooth Transitions", false));
	public final NumberSetting smoothSpeed = add(new NumberSetting("Smooth Speed", 10, 2, 25, 1)
			.visibleWhen(smoothFov::isEnabled));

	private Identifier sprintId;
	private Identifier speedEffectId;
	private Identifier slownessEffectId;
	private float smoothedModifier = -1f;
	private long lastNanos;

	public CustomFov() {
		super("Dynamic FOV", "Scales and filters sprint, potion, and bow FOV changes", Category.VISUALS);
	}

	/** Computes the modified FOV factor for {@link AbstractClientPlayer#getFieldOfViewModifier(boolean, float)}. */
	public float computeForPlayer(AbstractClientPlayer player, boolean firstPerson, float vanillaEffectScale) {
		if (player.isUsingItem() && !player.getUseItem().is(Items.BOW) && firstPerson && player.isScoping()) {
			return spyglassOverride.isEnabled() ? spyglassFactor.floatValue() / 100.0f : 0.1f;
		}

		float walkingSpeed = player.getAbilities().getWalkingSpeed();
		float effectiveSpeedRatio = 1.0f;
		if (walkingSpeed != 0.0f) {
			double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
			if (attr != null) {
				ensureModifierIds();
				AttributeModifier sprintMod = attr.getModifier(sprintId);
				if (sprintMod != null) {
					if (!sprintFov.isEnabled()) {
						speed = stripTotalMultiplier(speed, sprintMod);
					} else if (Math.abs(sprintStrength.get() - 100.0) > 1e-4) {
						double stripped = stripTotalMultiplier(speed, sprintMod);
						double scaledAmt = sprintMod.amount() * (sprintStrength.get() / 100.0);
						speed = stripped * (1.0 + scaledAmt);
					}
				}
				if (!speedFov.isEnabled()) {
					speed = stripTotalMultiplier(speed, attr.getModifier(speedEffectId));
				}
				if (!slownessFov.isEnabled()) {
					speed = stripTotalMultiplier(speed, attr.getModifier(slownessEffectId));
				}
			}
			effectiveSpeedRatio = (float) (speed / walkingSpeed);
		}

		boolean usingBow = player.isUsingItem() && player.getUseItem().is(Items.BOW);
		float target = computeModifier(
				player.getAbilities().flying,
				flyingFov.isEnabled(),
				flyingStrength.floatValue() / 100.0f,
				effectiveSpeedRatio,
				usingBow,
				bowFov.isEnabled(),
				bowStrength.floatValue() / 100.0f,
				player.getTicksUsingItem(),
				vanillaEffectScale,
				scale.floatValue());

		if (!smoothFov.isEnabled()) {
			smoothedModifier = target;
			lastNanos = 0L;
			return target;
		}
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;
		if (smoothedModifier < 0f) {
			smoothedModifier = target;
		} else {
			float alpha = (float) (1.0 - Math.exp(-smoothSpeed.get() * dt));
			smoothedModifier += (target - smoothedModifier) * alpha;
		}
		return Math.max(0.1f, Math.min(2.0f, smoothedModifier));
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
		return computeModifier(flying, allowFlyingFov, 1.0f, effectiveSpeedRatio, usingBow, allowBowFov, 1.0f,
				bowUseTicks, vanillaEffectScale, customScalePercent);
	}

	/** Extended FOV modifier calculation supporting independent flying and bow draw strength multipliers. */
	public static float computeModifier(
			boolean flying,
			boolean allowFlyingFov,
			float flyingStrengthMult,
			float effectiveSpeedRatio,
			boolean usingBow,
			boolean allowBowFov,
			float bowStrengthMult,
			int bowUseTicks,
			float vanillaEffectScale,
			float customScalePercent) {
		float f = 1.0f;
		if (flying && allowFlyingFov) {
			f *= 1.0f + 0.1f * Math.max(0.0f, flyingStrengthMult);
		}
		if (Float.isFinite(effectiveSpeedRatio) && effectiveSpeedRatio > 0.0f) {
			f *= (effectiveSpeedRatio + 1.0f) / 2.0f;
		}
		if (usingBow && allowBowFov) {
			float draw = Math.min(Math.max(0, bowUseTicks) / 20.0f, 1.0f);
			f *= Math.max(0.25f, 1.0f - draw * draw * 0.15f * Math.max(0.0f, bowStrengthMult));
		}
		float combinedScale = Math.max(0.0f, vanillaEffectScale) * (Math.max(0.0f, customScalePercent) / 100.0f);
		float result = 1.0f + combinedScale * (f - 1.0f);
		return Math.max(0.1f, Math.min(2.0f, result));
	}

	@Override
	protected void onDisable() {
		smoothedModifier = -1f;
		lastNanos = 0L;
	}
}
