package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Screen overlays and camera effects you can hide or tone down (No Render / No Hurt Cam / Low Fire in one place). */
public class RenderTweaks extends Module {
	public final NumberSetting hurtCam = add(new NumberSetting("Hurt Cam", 0, 0, 100, 5, "%"));
	public final ModeSetting fire = add(new ModeSetting("Fire Overlay", "Low", "Vanilla", "Low", "Hidden"));
	public final NumberSetting fireHeight = add(new NumberSetting("Fire Offset", 0.3, 0.05, 0.6, 0.05).visibleWhen(() -> fire.is("Low")));
	public final BoolSetting blueFire = add(new BoolSetting("Blue Fire", false).visibleWhen(() -> !fire.is("Hidden")));
	public final BoolSetting pumpkin = add(new BoolSetting("Pumpkin", true));
	public final BoolSetting vignette = add(new BoolSetting("Vignette", true));
	public final BoolSetting water = add(new BoolSetting("Water Overlay", true));
	public final BoolSetting inWall = add(new BoolSetting("In-Wall Overlay", true));
	public final BoolSetting powderSnow = add(new BoolSetting("Powder Snow", true));
	public final BoolSetting totem = add(new BoolSetting("Totem Animation", false));
	public final BoolSetting badEffects = add(new BoolSetting("Bad Effects", true));

	public RenderTweaks() {
		super("Render Tweaks", "Hide or tone down overlays, hurt cam and fire", Category.VISUALS);
		setDescriptionRu("Убирает оверлеи, тряску при уроне и огонь на экране");
		setNameRu("Твики рендера");
	}

	public double hurtCamScale() {
		return hurtCam.get() / 100.0;
	}
}
