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
	public final ModeSetting style = add(new ModeSetting("Style", "Smooth", "Vanilla", "Smooth", "Chop", "Spin"));
	public final NumberSetting speed = add(new NumberSetting("Animation Speed", 1, 0.3, 2.5, 0.1, "x"));
	public final BoolSetting handBob = add(new BoolSetting("Hand Bob", true));
	public final NumberSetting inertia = add(new NumberSetting("Hand Inertia", 100, 0, 300, 10, "%"));

	public HandAnimations() {
		super("Hand Animations", "Swing style and speed, hand bob and inertia", Category.VISUALS);
		setDescriptionRu("Стиль и скорость взмаха, покачивание и инерция руки");
		setNameRu("Анимации руки");
	}

	/** Swing duration of your own player in ticks after the speed multiplier (min 1). */
	public int swingDuration(int vanilla) {
		return Math.max(1, (int) Math.round(vanilla / speed.get()));
	}

	/** Factor for the vanilla 0.1 hand-lag (inertia) multiplier. */
	public float inertiaScale() {
		return inertia.floatValue() / 100f;
	}

	/** @return false to keep the vanilla attack transform. */
	public boolean applyAttack(PoseStack pose, HumanoidArm arm, float t) {
		int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
		switch (style.get()) {
			case "Smooth" -> {
				float s = Mth.sin(t * (float) Math.PI);
				pose.rotateDegrees(Axis.YP, invert * (45.0F - s * 25.0F));
				pose.rotateDegrees(Axis.XP, s * -55.0F);
				pose.rotateDegrees(Axis.YP, invert * -45.0F);
				return true;
			}
			case "Chop" -> {
				float s = Mth.sin(Mth.sqrt(t) * (float) Math.PI);
				pose.translate(0, s * 0.08F, 0);
				pose.rotateDegrees(Axis.XP, s * -90.0F);
				return true;
			}
			case "Spin" -> {
				pose.rotateDegrees(Axis.YP, invert * -360.0F * t);
				return true;
			}
			default -> {
				return false;
			}
		}
	}
}
