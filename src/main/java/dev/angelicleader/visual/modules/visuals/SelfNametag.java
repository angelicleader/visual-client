package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Shows your own nametag above your head in third person with visibility filters. */
public class SelfNametag extends Module {
	public final ModeSetting perspective = add(new ModeSetting("Perspective", "Both", "Both", "Back Only", "Front Only"));
	public final BoolSetting showWhileSneaking = add(new BoolSetting("Show While Sneaking", true));
	public final BoolSetting showWhileInvisible = add(new BoolSetting("Show While Invisible", false));
	public final BoolSetting showWhenHudHidden = add(new BoolSetting("Show When F1", false));
	public final BoolSetting showWhileRiding = add(new BoolSetting("Show While Riding", true));
	public final BoolSetting showWhileSwimming = add(new BoolSetting("Show While Swimming", true));
	public final NumberSetting maxDistance = add(new NumberSetting("Max Distance", 32, 2, 64, 1, "m"));

	public SelfNametag() {
		super("Self Nametag", "Shows your own nametag in third person", Category.VISUALS);
	}

	/** Pure visibility evaluator called by LivingEntityRendererMixin. */
	public boolean shouldShow(boolean firstPerson, boolean frontThirdPerson, boolean hudHidden,
			boolean invisible, boolean sneaking, boolean passenger, boolean swimming, double distanceSq) {
		if (firstPerson) {
			return false;
		}
		if (perspective.is("Back Only") && frontThirdPerson) {
			return false;
		}
		if (perspective.is("Front Only") && !frontThirdPerson) {
			return false;
		}
		if (hudHidden && !showWhenHudHidden.isEnabled()) {
			return false;
		}
		if (invisible && !showWhileInvisible.isEnabled()) {
			return false;
		}
		if (sneaking && !showWhileSneaking.isEnabled()) {
			return false;
		}
		if (passenger && !showWhileRiding.isEnabled()) {
			return false;
		}
		if (swimming && !showWhileSwimming.isEnabled()) {
			return false;
		}
		double max = maxDistance.get();
		return distanceSq <= max * max;
	}
}
