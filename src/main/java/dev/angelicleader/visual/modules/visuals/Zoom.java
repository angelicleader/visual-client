package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** Hold or toggle the zoom key to zoom in (smoothly); scroll while zooming to change the zoom. Camera FOV only. */
public class Zoom extends Module {
	public final BindSetting key = add(new BindSetting("Zoom Key", InputConstants.KEY_C));
	public final ModeSetting activation = add(new ModeSetting("Activation", "Hold", "Hold", "Toggle"));
	public final NumberSetting factor = add(new NumberSetting("Zoom", 4, 1.5, 50, 0.5, "x"));
	public final BoolSetting smooth = add(new BoolSetting("Smooth", true));
	public final NumberSetting speed = add(new NumberSetting("Speed", 12, 2, 30, 1).visibleWhen(smooth::isEnabled));
	public final BoolSetting scroll = add(new BoolSetting("Scroll Adjust", true));
	public final NumberSetting scrollStep = add(new NumberSetting("Scroll Step", 15, 5, 50, 5, "%")
			.visibleWhen(scroll::isEnabled));
	public final NumberSetting minZoom = add(new NumberSetting("Min Zoom", 1.1, 1.1, 10.0, 0.1, "x")
			.visibleWhen(scroll::isEnabled));
	public final NumberSetting maxZoom = add(new NumberSetting("Max Zoom", 50.0, 5.0, 100.0, 1.0, "x")
			.visibleWhen(scroll::isEnabled));
	public final BoolSetting resetScroll = add(new BoolSetting("Reset Scroll", true).visibleWhen(scroll::isEnabled));
	public final BoolSetting sensitivity = add(new BoolSetting("Lower Sensitivity", true));
	public final NumberSetting sensitivityMultiplier = add(new NumberSetting("Sensitivity Scale", 100, 10, 200, 5, "%")
			.visibleWhen(sensitivity::isEnabled));
	public final BoolSetting hideHand = add(new BoolSetting("Hide Hand", false));
	public final BoolSetting smoothMouse = add(new BoolSetting("Smooth Mouse", false));
	public final NumberSetting mouseSmoothing = add(new NumberSetting("Mouse Smoothing", 8, 2, 20, 1)
			.visibleWhen(smoothMouse::isEnabled));

	private double current = 1;
	private double scrollFactor = -1;
	private long lastNanos;
	private long lastMouseNanos;
	private boolean forced;
	private boolean toggled;
	private boolean wasKeyDown;
	private double pendingMouseX;
	private double pendingMouseY;

	public Zoom() {
		super("Zoom", "Hold the key to zoom in, scroll to adjust", Category.VISUALS);
	}

	/** Lets tests (or other code) hold the zoom without a physical key. */
	public void setForced(boolean forced) {
		this.forced = forced;
	}

	/** Pure rising-edge toggle transition helper for Toggle activation mode. */
	public static boolean nextToggleZoom(boolean active, boolean keyDown, boolean prevKeyDown) {
		return keyDown && !prevKeyDown ? !active : active;
	}

	private boolean isPhysicalKeyDown() {
		Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.gui.screen() == null && key.isBound() && InputConstants.isKeyDown(key.key());
	}

	@Override
	public void onTick() {
		if (activation.is("Toggle")) {
			boolean down = isPhysicalKeyDown();
			toggled = nextToggleZoom(toggled, down, wasKeyDown);
			wasKeyDown = down;
		} else {
			toggled = false;
			wasKeyDown = false;
		}
	}

	public boolean isHeld() {
		if (!isEnabled()) {
			return false;
		}
		if (forced) {
			return true;
		}
		return activation.is("Toggle") ? toggled : isPhysicalKeyDown();
	}

	/** True when first-person hands should be hidden while zoomed in. */
	public boolean shouldHideHand() {
		return isEnabled() && hideHand.isEnabled() && current > 1.05;
	}

	private double target() {
		if (!isHeld()) {
			if (resetScroll.isEnabled()) {
				scrollFactor = -1;
			}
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
		double step = 1.0 + scrollStep.get() / 100.0;
		scrollFactor = ZoomMath.scroll(base, Math.signum(wheel), step, minZoom.get(), maxZoom.get());
		return true;
	}

	public double sensitivityScale() {
		if (!sensitivity.isEnabled() || current <= 1) {
			return 1;
		}
		return Math.max(0.01, (1.0 / current) * (sensitivityMultiplier.get() / 100.0));
	}

	/** Smooths mouse turns while zoomed when Smooth Mouse is enabled. */
	public double[] filterMouse(double dx, double dy) {
		long now = System.nanoTime();
		double dt = lastMouseNanos == 0L ? 1.0 / 60.0 : Math.min(0.1, (now - lastMouseNanos) / 1e9);
		lastMouseNanos = now;
		return filterMouse(dx, dy, dt);
	}

	/** Pure testable mouse smoothing while zoomed. */
	public double[] filterMouse(double dx, double dy, double dt) {
		if (!smoothMouse.isEnabled() || current <= 1.05) {
			pendingMouseX = 0;
			pendingMouseY = 0;
			return new double[] {dx, dy};
		}
		pendingMouseX += dx;
		pendingMouseY += dy;
		double rate = 24.0 / Math.max(1.0, mouseSmoothing.get());
		double frac = dt <= 0 ? 0 : 1.0 - Math.exp(-dt * rate);
		double outX = pendingMouseX * frac;
		double outY = pendingMouseY * frac;
		pendingMouseX -= outX;
		pendingMouseY -= outY;
		return new double[] {outX, outY};
	}

	@Override
	protected void onDisable() {
		current = 1;
		scrollFactor = -1;
		forced = false;
		toggled = false;
		wasKeyDown = false;
		pendingMouseX = 0;
		pendingMouseY = 0;
		lastMouseNanos = 0L;
	}
}
