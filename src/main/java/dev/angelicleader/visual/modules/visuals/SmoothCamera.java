package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * Cinematic damped camera look with framerate-independent exponential smoothing and optional hold-key activation.
 */
public class SmoothCamera extends Module {
	private static final double SNAP_EPSILON = 1.0E-6;
	private static final double MAX_DT = 0.25;

	public final ModeSetting activation = add(new ModeSetting("Activation", "Always On", "Always On", "Hold Key"));
	public final BindSetting holdKey = add(new BindSetting("Hold Key", InputConstants.KEY_V)
			.visibleWhen(() -> activation.is("Hold Key")));
	public final NumberSetting smoothness = add(new NumberSetting("Smoothness", 8.0, 1.0, 20.0, 0.5));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.25, 2.5, 0.05, "x"));

	private double pendingX;
	private double pendingY;
	private boolean forcedActive;

	public SmoothCamera() {
		super("Smooth Camera", "Cinematic damped camera look smoothing", Category.VISUALS);
	}

	/** Lets tests simulate hold-key activation without a GLFW window. */
	public void setForcedActive(boolean forcedActive) {
		this.forcedActive = forcedActive;
	}

	/** True when smoothing should actively damp mouse look deltas right now. */
	public boolean isActivelySmoothing() {
		if (!isEnabled()) {
			return false;
		}
		if (activation.is("Always On") || forcedActive) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.gui.screen() == null && holdKey.isBound() && InputConstants.isKeyDown(holdKey.key());
	}

	/** Converts the user-facing smoothness + speed sliders into a decay rate (1/seconds). */
	public static double dampingRate(double smoothness, double speedMultiplier) {
		double s = Math.max(0.5, smoothness);
		double mult = Math.max(0.1, speedMultiplier);
		return (24.0 / s) * mult;
	}

	/** Framerate-independent fraction of the remaining look delta applied during a frame of {@code dtSeconds}. */
	public static double stepFraction(double dtSeconds, double smoothness, double speedMultiplier) {
		if (dtSeconds <= 0.0 || !Double.isFinite(dtSeconds)) {
			return 0.0;
		}
		double clampedDt = Math.min(MAX_DT, dtSeconds);
		return 1.0 - Math.exp(-dampingRate(smoothness, speedMultiplier) * clampedDt);
	}

	/**
	 * Feeds raw mouse look delta {@code (dx, dy)} into the exponential damper and returns the damped turn
	 * {@code [outX, outY]} for this frame. Preserves exact total mouse displacement over time without overshoot.
	 */
	public double[] filter(double dx, double dy, double dtSeconds) {
		pendingX += dx;
		pendingY += dy;
		double alpha = stepFraction(dtSeconds, smoothness.get(), speed.get());
		double outX = pendingX * alpha;
		double outY = pendingY * alpha;
		pendingX -= outX;
		pendingY -= outY;
		if (Math.abs(pendingX) < SNAP_EPSILON) {
			outX += pendingX;
			pendingX = 0.0;
		}
		if (Math.abs(pendingY) < SNAP_EPSILON) {
			outY += pendingY;
			pendingY = 0.0;
		}
		return new double[]{outX, outY};
	}

	public double pendingX() {
		return pendingX;
	}

	public double pendingY() {
		return pendingY;
	}

	public void reset() {
		pendingX = 0.0;
		pendingY = 0.0;
	}

	@Override
	protected void onDisable() {
		reset();
		forcedActive = false;
	}
}
