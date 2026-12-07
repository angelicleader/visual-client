package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * Cinematic damped camera look with framerate-independent exponential smoothing, axis filters and hold/toggle key activation.
 */
public class SmoothCamera extends Module {
	private static final double SNAP_EPSILON = 1.0E-6;
	private static final double MAX_DT = 0.25;

	public final ModeSetting activation = add(new ModeSetting("Activation", "Always On", "Always On", "Hold Key", "Toggle Key"));
	public final BindSetting holdKey = add(new BindSetting("Hold Key", InputConstants.KEY_V)
			.visibleWhen(() -> !activation.is("Always On")));
	public final NumberSetting smoothness = add(new NumberSetting("Smoothness", 8.0, 1.0, 20.0, 0.5));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.25, 2.5, 0.05, "x"));
	public final NumberSetting verticalScale = add(new NumberSetting("Vertical Smooth", 100, 25, 200, 5, "%"));
	public final NumberSetting sensitivityScale = add(new NumberSetting("Sensitivity", 100, 20, 200, 5, "%"));
	public final ModeSetting axisMode = add(new ModeSetting("Axis", "Both", "Both", "Horizontal Only", "Vertical Only"));
	public final BoolSetting thirdPersonOnly = add(new BoolSetting("Third Person Only", false));
	public final BoolSetting snapOnRelease = add(new BoolSetting("Snap on Release", true)
			.visibleWhen(() -> !activation.is("Always On")));

	private double pendingX;
	private double pendingY;
	private boolean forcedActive;
	private boolean toggledActive;
	private boolean wasKeyDown;

	public SmoothCamera() {
		super("Smooth Camera", "Cinematic damped camera look smoothing", Category.VISUALS);
	}

	/** Lets tests simulate hold-key activation without a GLFW window. */
	public void setForcedActive(boolean forcedActive) {
		this.forcedActive = forcedActive;
	}

	private boolean isPhysicalKeyDown() {
		Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.gui.screen() == null && holdKey.isBound() && InputConstants.isKeyDown(holdKey.key());
	}

	@Override
	public void onTick() {
		if (activation.is("Toggle Key")) {
			boolean down = isPhysicalKeyDown();
			if (down && !wasKeyDown) {
				toggledActive = !toggledActive;
			}
			wasKeyDown = down;
		} else {
			toggledActive = false;
			wasKeyDown = false;
		}
	}

	/** True when smoothing should actively damp mouse look deltas right now. */
	public boolean isActivelySmoothing() {
		if (!isEnabled()) {
			return false;
		}
		if (thirdPersonOnly.isEnabled()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc != null && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
				return false;
			}
		}
		if (activation.is("Always On") || forcedActive) {
			return true;
		}
		if (activation.is("Toggle Key")) {
			return toggledActive;
		}
		return isPhysicalKeyDown();
	}

	/** True when residual pending delta should continue decaying after key release instead of snapping. */
	public boolean hasPendingGlide() {
		return !snapOnRelease.isEnabled() && (Math.abs(pendingX) > SNAP_EPSILON || Math.abs(pendingY) > SNAP_EPSILON);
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
		double sens = sensitivityScale.get() / 100.0;
		double sx = dx * sens;
		double sy = dy * sens;
		boolean smoothX = !axisMode.is("Vertical Only");
		boolean smoothY = !axisMode.is("Horizontal Only");

		double outX;
		if (smoothX) {
			pendingX += sx;
			double alphaX = stepFraction(dtSeconds, smoothness.get(), speed.get());
			outX = pendingX * alphaX;
			pendingX -= outX;
			if (Math.abs(pendingX) < SNAP_EPSILON) {
				outX += pendingX;
				pendingX = 0.0;
			}
		} else {
			pendingX = 0.0;
			outX = sx;
		}

		double outY;
		if (smoothY) {
			pendingY += sy;
			double vSmooth = Math.max(0.5, smoothness.get() * (verticalScale.get() / 100.0));
			double alphaY = stepFraction(dtSeconds, vSmooth, speed.get());
			outY = pendingY * alphaY;
			pendingY -= outY;
			if (Math.abs(pendingY) < SNAP_EPSILON) {
				outY += pendingY;
				pendingY = 0.0;
			}
		} else {
			pendingY = 0.0;
			outY = sy;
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
		toggledActive = false;
		wasKeyDown = false;
	}
}
