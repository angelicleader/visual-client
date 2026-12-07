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
	public final NumberSetting fireScale = add(new NumberSetting("Fire Scale", 100, 30, 150, 5, "%").visibleWhen(() -> !fire.is("Hidden")));
	public final BoolSetting blueFire = add(new BoolSetting("Blue Fire", false).visibleWhen(() -> !fire.is("Hidden")));
	public final BoolSetting pumpkin = add(new BoolSetting("Pumpkin", true));
	public final BoolSetting vignette = add(new BoolSetting("Vignette", true));
	public final BoolSetting water = add(new BoolSetting("Water Overlay", true));
	public final BoolSetting inWall = add(new BoolSetting("In-Wall Overlay", true));
	public final BoolSetting powderSnow = add(new BoolSetting("Powder Snow", true));
	public final BoolSetting totem = add(new BoolSetting("Totem Animation", false));
	public final BoolSetting badEffects = add(new BoolSetting("Bad Effects", true));
	public final BoolSetting portalOverlay = add(new BoolSetting("Portal Overlay", true));
	public final BoolSetting nauseaWobble = add(new BoolSetting("Nausea Wobble", true));
	public final BoolSetting darknessPulse = add(new BoolSetting("Darkness Pulse", true));

	public RenderTweaks() {
		super("Render Tweaks", "Hide or tone down overlays, hurt cam and fire", Category.VISUALS);
	}

	public double hurtCamScale() {
		return hurtCam.get() / 100.0;
	}

	public float fireScaleFactor() {
		return fireScale.floatValue() / 100f;
	}

	public boolean hidePortal() {
		return portalOverlay.isEnabled();
	}

	public boolean hideNausea() {
		return nauseaWobble.isEnabled();
	}

	public boolean hideDarknessPulse() {
		return darknessPulse.isEnabled() || badEffects.isEnabled();
	}
}
