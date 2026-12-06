package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.world.InteractionHand;

/** Moves and scales the first-person hands and held items (view model). */
public class CustomHand extends Module {
	public final NumberSetting x = add(new NumberSetting("X", 0, -1, 1, 0.05));
	public final NumberSetting y = add(new NumberSetting("Y", 0, -1, 1, 0.05));
	public final NumberSetting z = add(new NumberSetting("Z", 0, -1, 1, 0.05));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1, 0.3, 2, 0.05));
	public final BoolSetting mirrorOffhand = add(new BoolSetting("Mirror Off Hand", true));

	public CustomHand() {
		super("Custom Hand", "Hand position and size in first person", Category.VISUALS);
		setDescriptionRu("Положение и размер руки от первого лица");
		setNameRu("Своя рука");
	}

	public void apply(PoseStack poseStack, InteractionHand hand) {
		float dir = hand == InteractionHand.OFF_HAND && mirrorOffhand.isEnabled() ? -1f : 1f;
		poseStack.translate(x.floatValue() * dir, y.floatValue(), z.floatValue());
		float s = scale.floatValue();
		poseStack.scale(s, s, s);
	}
}
