package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** Hold the zoom key to zoom in (smoothly); scroll while holding to change the zoom. Camera FOV only. */
public class Zoom extends Module {
	public final BindSetting key = add(new BindSetting("Zoom Key", InputConstants.KEY_C));
	public final NumberSetting factor = add(new NumberSetting("Zoom", 4, 1.5, 50, 0.5, "x"));
	public final BoolSetting smooth = add(new BoolSetting("Smooth", true));
	public final NumberSetting speed = add(new NumberSetting("Speed", 12, 2, 30, 1).visibleWhen(smooth::isEnabled));
	public final BoolSetting scroll = add(new BoolSetting("Scroll Adjust", true));
	public final BoolSetting sensitivity = add(new BoolSetting("Lower Sensitivity", true));

	private double current = 1;
	private double scrollFactor = -1;
	private long lastNanos;
	private boolean forced;

	public Zoom() {
		super("Zoom", "Hold the key to zoom in, scroll to adjust", Category.VISUALS);
		setDescriptionRu("Зажмите клавишу для приближения, колесо меняет зум");
		setNameRu("Зум");
	}

	/** Lets tests (or other code) hold the zoom without a physical key. */
	public void setForced(boolean forced) {
		this.forced = forced;
	}

	public boolean isHeld() {
		if (!isEnabled()) {
			return false;
		}
		if (forced) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return mc.gui.screen() == null && key.isBound() && InputConstants.isKeyDown(key.key());
	}

	private double target() {
		if (!isHeld()) {
			scrollFactor = -1;
			return 1;
		}
		return scrollFactor > 0 ? scrollFactor : factor.get();
	}

	/** Called once per frame from Camera.calculateFov. */
	public float applyFov(float fov) {
		long now = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1e9);
		lastNanos = now;
		double t = target();
		current = smooth.isEnabled() ? ZoomMath.approach(current, t, dt, speed.get()) : t;
		return (float) (fov / current);
	}

	public double currentFactor() {
		return current;
	}

	/** @return true if the scroll was consumed by the zoom. */
	public boolean onScroll(double wheel) {
		if (!scroll.isEnabled() || !isHeld() || wheel == 0) {
			return false;
		}
		double base = scrollFactor > 0 ? scrollFactor : factor.get();
		scrollFactor = ZoomMath.scroll(base, Math.signum(wheel), 1.1, 50);
		return true;
	}

	public double sensitivityScale() {
		return sensitivity.isEnabled() && current > 1 ? 1 / current : 1;
	}

	@Override
	protected void onDisable() {
		current = 1;
		scrollFactor = -1;
		forced = false;
	}
}
