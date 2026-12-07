package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.world.InteractionHand;

/** Moves, rotates and scales the first-person hands and held items (view model). */
public class CustomHand extends Module {
	public final NumberSetting x = add(new NumberSetting("X", 0, -1, 1, 0.05));
	public final NumberSetting y = add(new NumberSetting("Y", 0, -1, 1, 0.05));
	public final NumberSetting z = add(new NumberSetting("Z", 0, -1, 1, 0.05));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1, 0.3, 2, 0.05));
	public final NumberSetting rotX = add(new NumberSetting("Pitch", 0, -180, 180, 5, "°"));
	public final NumberSetting rotY = add(new NumberSetting("Yaw", 0, -180, 180, 5, "°"));
	public final NumberSetting rotZ = add(new NumberSetting("Roll", 0, -180, 180, 5, "°"));
	public final BoolSetting mirrorOffhand = add(new BoolSetting("Mirror Off Hand", true));
	public final BoolSetting separateOffhand = add(new BoolSetting("Separate Off Hand", false));
	public final NumberSetting offX = add(new NumberSetting("Off Hand X", 0, -1, 1, 0.05)
			.visibleWhen(separateOffhand::isEnabled));
	public final NumberSetting offY = add(new NumberSetting("Off Hand Y", 0, -1, 1, 0.05)
			.visibleWhen(separateOffhand::isEnabled));
	public final NumberSetting offZ = add(new NumberSetting("Off Hand Z", 0, -1, 1, 0.05)
			.visibleWhen(separateOffhand::isEnabled));
	public final NumberSetting offScale = add(new NumberSetting("Off Hand Scale", 1, 0.3, 2, 0.05)
			.visibleWhen(separateOffhand::isEnabled));
	public final BoolSetting hideOffhand = add(new BoolSetting("Hide Off Hand", false));
	public final BoolSetting hideEmptyHand = add(new BoolSetting("Hide Empty Hand", false));
	public final BoolSetting affectWhileUsing = add(new BoolSetting("Affect While Using", true));

	public CustomHand() {
		super("Custom Hand", "Hand position and size in first person", Category.VISUALS);
	}

	/** Whether rendering of the given hand should be skipped entirely. */
	public boolean shouldSkipHand(InteractionHand hand, boolean itemEmpty) {
		if (hand == InteractionHand.OFF_HAND && hideOffhand.isEnabled()) {
			return true;
		}
		return hideEmptyHand.isEnabled() && itemEmpty;
	}

	public void apply(PoseStack poseStack, InteractionHand hand) {
		boolean off = hand == InteractionHand.OFF_HAND;
		float dir = off && mirrorOffhand.isEnabled() ? -1f : 1f;
		float tx = off && separateOffhand.isEnabled() ? offX.floatValue() : x.floatValue() * dir;
		float ty = off && separateOffhand.isEnabled() ? offY.floatValue() : y.floatValue();
		float tz = off && separateOffhand.isEnabled() ? offZ.floatValue() : z.floatValue();
		float s = off && separateOffhand.isEnabled() ? offScale.floatValue() : scale.floatValue();

		poseStack.translate(tx, ty, tz);
		if (rotX.floatValue() != 0f) {
			poseStack.rotateDegrees(Axis.XP, rotX.floatValue());
		}
		if (rotY.floatValue() != 0f) {
			poseStack.rotateDegrees(Axis.YP, rotY.floatValue() * dir);
		}
		if (rotZ.floatValue() != 0f) {
			poseStack.rotateDegrees(Axis.ZP, rotZ.floatValue() * dir);
		}
		poseStack.scale(s, s, s);
	}
}
