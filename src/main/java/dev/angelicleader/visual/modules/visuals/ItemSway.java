package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/**
 * Smooth delayed first-person hand and held-item inertia with directional tilt and optional idle breathing motion.
 */
public class ItemSway extends Module {
	private static final double MAX_DT = 0.1;

	public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.2, 3.0, 0.1, "x"));
	public final NumberSetting smoothness = add(new NumberSetting("Smoothness", 10.0, 2.0, 25.0, 1.0));
	public final NumberSetting translateScale = add(new NumberSetting("Shift Strength", 100, 0, 250, 10, "%"));
	public final NumberSetting tilt = add(new NumberSetting("Directional Tilt", 1.0, 0.0, 2.5, 0.1, "x"));
	public final NumberSetting rollScale = add(new NumberSetting("Roll Tilt", 100, 0, 250, 10, "%")
			.visibleWhen(() -> tilt.get() > 0.0));
	public final NumberSetting verticalScale = add(new NumberSetting("Vertical Sway", 100, 0, 200, 10, "%"));
	public final NumberSetting maxAngle = add(new NumberSetting("Max Angle", 12.0, 2.0, 30.0, 1.0, "°"));
	public final BoolSetting invertDirection = add(new BoolSetting("Invert Sway", false));
	public final BoolSetting affectOffhand = add(new BoolSetting("Affect Off Hand", true));
	public final BoolSetting calmWhileUsing = add(new BoolSetting("Calm While Using", false));
	public final BoolSetting idleBreathing = add(new BoolSetting("Idle Breathing", false));
	public final NumberSetting breathStrength = add(new NumberSetting("Breath Amount", 1.0, 0.2, 3.0, 0.1, "x")
			.visibleWhen(idleBreathing::isEnabled));

	private boolean initialized;
	private float prevYaw;
	private float prevPitch;
	private float swayYaw;
	private float swayPitch;
	private long lastNanos;

	public ItemSway() {
		super("Item Sway", "Delayed first-person hand inertia and directional tilt", Category.VISUALS);
	}

	/** Called once per rendered frame from FirstPersonHandsAndItemsRenderer.submitHandsWithItems. */
	public void update(float viewXRot, float viewYRot) {
		long now = System.nanoTime();
		if (!initialized) {
			prevYaw = viewYRot;
			prevPitch = viewXRot;
			lastNanos = now;
			initialized = true;
			return;
		}
		double dt = Math.min(MAX_DT, Math.max(0.0, (now - lastNanos) / 1.0E9));
		lastNanos = now;
		float dYaw = wrapDegrees(viewYRot - prevYaw);
		float dPitch = viewXRot - prevPitch;
		prevYaw = viewYRot;
		prevPitch = viewXRot;
		stepSway(dYaw, dPitch, dt);
	}

	/** Pure-Java sway integrator (exponential return to rest + clamped look impulse). */
	public void stepSway(float deltaYaw, float deltaPitch, double dtSeconds) {
		float limit = maxAngle.floatValue();
		float str = strength.floatValue();
		swayYaw = clamp(swayYaw + deltaYaw * 0.35f * str, -limit, limit);
		swayPitch = clamp(swayPitch + deltaPitch * 0.35f * str, -limit, limit);
		if (dtSeconds > 0.0) {
			double decay = Math.exp(-smoothness.get() * Math.min(MAX_DT, dtSeconds));
			swayYaw *= (float) decay;
			swayPitch *= (float) decay;
			if (Math.abs(swayYaw) < 1.0E-4f) {
				swayYaw = 0.0f;
			}
			if (Math.abs(swayPitch) < 1.0E-4f) {
				swayPitch = 0.0f;
			}
		}
	}

	/** Applies smooth sway offset and directional roll/pitch/yaw tilt to a first-person hand PoseStack. */
	public void apply(PoseStack poseStack, InteractionHand hand) {
		if (hand == InteractionHand.OFF_HAND && !affectOffhand.isEnabled()) {
			return;
		}
		float handSign = hand == InteractionHand.OFF_HAND ? -1.0f : 1.0f;
		float invert = invertDirection.isEnabled() ? -1.0f : 1.0f;
		float useDamp = 1.0f;
		if (calmWhileUsing.isEnabled()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc != null && mc.player != null && mc.player.isUsingItem()) {
				useDamp = 0.2f;
			}
		}
		float yaw = swayYaw * invert * useDamp;
		float pitch = swayPitch * invert * useDamp * (verticalScale.floatValue() / 100.0f);
		float shift = translateScale.floatValue() / 100.0f;
		float breathX = 0.0f;
		float breathY = 0.0f;
		if (idleBreathing.isEnabled()) {
			double t = (System.nanoTime() % 60_000_000_000L) / 1.0E9;
			float bAmp = breathStrength.floatValue() * 0.008f * useDamp;
			breathX = (float) Math.sin(t * 1.4) * bAmp * handSign;
			breathY = (float) Math.sin(t * 2.8) * bAmp * 0.7f;
		}
		poseStack.translate(-yaw * 0.0055f * shift + breathX, pitch * 0.0045f * shift + breathY, 0.0f);
		float tiltScale = tilt.floatValue();
		if (tiltScale > 0.0f) {
			poseStack.rotateDegrees(Axis.YP, -yaw * 0.65f * tiltScale);
			poseStack.rotateDegrees(Axis.XP, pitch * 0.65f * tiltScale);
			poseStack.rotateDegrees(Axis.ZP, -yaw * 0.85f * tiltScale * (rollScale.floatValue() / 100.0f) * handSign);
		}
	}

	public float swayYaw() {
		return swayYaw;
	}

	public float swayPitch() {
		return swayPitch;
	}

	public void reset() {
		initialized = false;
		swayYaw = 0.0f;
		swayPitch = 0.0f;
		lastNanos = 0L;
	}

	@Override
	protected void onEnable() {
		reset();
	}

	@Override
	protected void onDisable() {
		reset();
	}

	public static float wrapDegrees(float degrees) {
		float f = degrees % 360.0f;
		if (f >= 180.0f) {
			f -= 360.0f;
		}
		if (f < -180.0f) {
			f += 360.0f;
		}
		return f;
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}
}
