package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** First-person swing style and speed, hand bob and hand inertia. Changes only how your own hand is drawn. */
public class HandAnimations extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Smooth", "Vanilla", "Smooth", "Chop", "Spin", "Slide", "Poke", "Sweep"));
	public final NumberSetting speed = add(new NumberSetting("Animation Speed", 1, 0.3, 2.5, 0.1, "x"));
	public final NumberSetting swingPower = add(new NumberSetting("Swing Power", 100, 25, 200, 5, "%")
			.visibleWhen(() -> !style.is("Vanilla")));
	public final NumberSetting swingReach = add(new NumberSetting("Swing Reach", 0, -0.4, 0.4, 0.02)
			.visibleWhen(() -> !style.is("Vanilla")));
	public final BoolSetting reverseSpin = add(new BoolSetting("Reverse Spin", false)
			.visibleWhen(() -> style.is("Spin")));
	public final BoolSetting mainHandOnly = add(new BoolSetting("Main Hand Only", false));
	public final BoolSetting handBob = add(new BoolSetting("Hand Bob", true));
	public final NumberSetting inertia = add(new NumberSetting("Hand Inertia", 100, 0, 300, 10, "%"));
	public final BoolSetting noEquipDip = add(new BoolSetting("Skip Equip Dip", false));
	public final NumberSetting equipDipScale = add(new NumberSetting("Equip Dip", 100, 0, 100, 5, "%")
			.visibleWhen(() -> !noEquipDip.isEnabled()));

	public HandAnimations() {
		super("Animations", "Swing style and speed, hand bob and inertia", Category.VISUALS);
	}

	/** Swing duration of your own player in ticks after the speed multiplier (min 1). */
	public int swingDuration(int vanilla) {
		return Math.max(1, (int) Math.round(vanilla / speed.get()));
	}

	/** Factor for the vanilla 0.1 hand-lag (inertia) multiplier. */
	public float inertiaScale() {
		return inertia.floatValue() / 100f;
	}

	/** Adjusts inverseArmHeight (equip/cooldown dip) according to Skip Equip Dip / Equip Dip %. */
	public float adjustEquipDip(float inverseArmHeight) {
		if (noEquipDip.isEnabled()) {
			return 0f;
		}
		return inverseArmHeight * (equipDipScale.floatValue() / 100f);
	}

	/** @return false to keep the vanilla attack transform. */
	public boolean applyAttack(PoseStack pose, HumanoidArm arm, float t) {
		int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
		float power = swingPower.floatValue() / 100f;
		float s = Mth.sin(t * (float) Math.PI);
		if (!style.is("Vanilla") && swingReach.floatValue() != 0f) {
			pose.translate(0f, 0f, -swingReach.floatValue() * s);
		}
		switch (style.get()) {
			case "Smooth" -> {
				pose.rotateDegrees(Axis.YP, invert * (45.0F - s * 25.0F * power));
				pose.rotateDegrees(Axis.XP, s * -55.0F * power);
				pose.rotateDegrees(Axis.YP, invert * -45.0F);
				return true;
			}
			case "Chop" -> {
				float sq = Mth.sin(Mth.sqrt(t) * (float) Math.PI);
				pose.translate(0, sq * 0.08F * power, 0);
				pose.rotateDegrees(Axis.XP, sq * -90.0F * power);
				return true;
			}
			case "Spin" -> {
				float dir = reverseSpin.isEnabled() ? 1f : -1f;
				pose.rotateDegrees(Axis.YP, invert * dir * 360.0F * t * power);
				return true;
			}
			case "Slide" -> {
				float sq = Mth.sin(Mth.sqrt(t) * (float) Math.PI);
				pose.translate(invert * -0.18F * sq * power, -0.06F * sq * power, -0.12F * sq * power);
				pose.rotateDegrees(Axis.ZP, invert * 28.0F * sq * power);
				pose.rotateDegrees(Axis.XP, -40.0F * sq * power);
				return true;
			}
			case "Poke" -> {
				float sq = Mth.sin(Mth.sqrt(t) * (float) Math.PI);
				pose.translate(0f, -0.04F * sq * power, -0.35F * sq * power);
				pose.rotateDegrees(Axis.XP, -22.0F * sq * power);
				return true;
			}
			case "Sweep" -> {
				float sq = Mth.sin(Mth.sqrt(t) * (float) Math.PI);
				pose.translate(invert * -0.22F * sq * power, 0.03F * s * power, -0.08F * sq * power);
				pose.rotateDegrees(Axis.YP, invert * 55.0F * sq * power);
				pose.rotateDegrees(Axis.ZP, invert * -35.0F * sq * power);
				return true;
			}
			default -> {
				return false;
			}
		}
	}
}
