package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Leaves glowing fading rings and footprint pads on the ground behind the player at each step. */
public class Footsteps extends Module {
	public final NumberSetting size = add(new NumberSetting("Size", 0.35, 0.15, 0.90, 0.05));
	public final NumberSetting duration = add(new NumberSetting("Duration", 1.2, 0.3, 4.0, 0.1, "s"));
	public final NumberSetting stride = add(new NumberSetting("Step Spacing", 0.60, 0.25, 1.50, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 75, 10, 100, 5, "%"));
	public final BoolSetting showPad = add(new BoolSetting("Footprint Pad", true));
	public final BoolSetting showLandings = add(new BoolSetting("Landing Ring", true));
	public final BoolSetting onlySprinting = add(new BoolSetting("Only Sprinting", false));
	public final BoolSetting hideSneaking = add(new BoolSetting("Hide Sneaking", false));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));

	private static final double FOOT_LATERAL = 0.15;
	private static final int MAX_STEPS = 48;

	private record StepMark(double x, double y, double z, float yawRad, boolean landing, long createdMs) {
	}

	private final Deque<StepMark> steps = new ArrayDeque<>();
	private double lastX, lastZ;
	private boolean hasLastPos;
	private boolean wasOnGround;
	private double distanceAccum;
	private boolean rightFoot;
	private int lastPlayerId = Integer.MIN_VALUE;

	public Footsteps() {
		super("Footsteps", "Glowing fading rings left behind on each step", Category.VISUALS);
	}

	/** Pure-Java fade alpha for a footstep mark. */
	public static float stepAlpha(float baseAlpha, float progress) {
		if (progress <= 0f || progress >= 1f) {
			return 0f;
		}
		float fadeIn = Math.min(1f, progress / 0.08f);
		float rem = 1f - progress;
		return Math.max(0f, Math.min(1f, baseAlpha * fadeIn * rem * rem));
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			resetState();
			return;
		}
		if (p.getId() != lastPlayerId) {
			resetState();
			lastPlayerId = p.getId();
			lastX = p.getX();
			lastZ = p.getZ();
			hasLastPos = true;
			wasOnGround = p.onGround();
			return;
		}

		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		double stepStride = stride.get();
		double x = p.getX();
		double y = p.getY() + 0.015;
		double z = p.getZ();
		float yawRad = p.getYRot() * Mth.DEG_TO_RAD;
		boolean suppressed = (hideSneaking.isEnabled() && p.isCrouching())
				|| (onlySprinting.isEnabled() && !p.isSprinting());

		if (p.onGround()) {
			if (!wasOnGround) {
				if (!suppressed && showLandings.isEnabled()) {
					// Soft landing ring under feet
					addStep(new StepMark(x, y, z, yawRad, true, now));
				}
				distanceAccum = 0.0;
			} else if (hasLastPos && !suppressed) {
				double dx = x - lastX;
				double dz = z - lastZ;
				double moved = Math.hypot(dx, dz);
				if (moved < 4.0) {
					distanceAccum += moved;
				}
				if (distanceAccum >= stepStride) {
					distanceAccum -= stepStride;
					float stepYaw = moved > 1.0E-4 ? (float) Math.atan2(-dx, dz) : yawRad;
					// Right vector perpendicular to movement heading
					float rx = -Mth.cos(stepYaw);
					float rz = -Mth.sin(stepYaw);
					double side = rightFoot ? FOOT_LATERAL : -FOOT_LATERAL;
					rightFoot = !rightFoot;
					addStep(new StepMark(x + rx * side, y, z + rz * side, stepYaw, false, now));
				}
			}
		} else {
			distanceAccum = 0.0;
		}

		lastX = x;
		lastZ = z;
		hasLastPos = true;
		wasOnGround = p.onGround();

		Iterator<StepMark> it = steps.iterator();
		while (it.hasNext()) {
			if (now - it.next().createdMs > durMs) {
				it.remove();
			}
		}
	}

	private void addStep(StepMark mark) {
		steps.addLast(mark);
		while (steps.size() > MAX_STEPS) {
			steps.pollFirst();
		}
	}

	private void resetState() {
		steps.clear();
		hasLastPos = false;
		wasOnGround = false;
		distanceAccum = 0.0;
		lastPlayerId = Integer.MIN_VALUE;
	}

	@Override
	protected void onDisable() {
		resetState();
	}

	public int activeStepCount() {
		return steps.size();
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (steps.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		float baseSize = size.floatValue();
		float baseAlpha = opacity.floatValue() / 100f;
		boolean drawPad = showPad.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		double rbSpeed = rainbowSpeed.get();
		int c1Static = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int c2Static = secondColor.argb() | 0xFF000000;
		Vec3 cam = camera.pos;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (StepMark step : steps) {
				float p = (now - step.createdMs) / (float) durMs;
				if (p >= 1f) {
					continue;
				}
				float a = stepAlpha(baseAlpha, p);
				if (a <= 0.004f) {
					continue;
				}
				int c1;
				int c2;
				if (isRainbow) {
					float hue = (float) (((step.createdMs / 1000.0) * 0.22 * rbSpeed) % 1.0);
					c1 = FxGeometry.rainbow(hue);
					c2 = FxGeometry.rainbow(hue + 0.25f);
				} else {
					c1 = c1Static;
					c2 = c2Static;
				}
				float sx = (float) (step.x - cam.x);
				float sy = (float) (step.y - cam.y);
				float sz = (float) (step.z - cam.z);

				float eased = (float) Easing.OUT_QUAD.apply(p);
				float ringR = baseSize * (step.landing ? (0.45f + 0.95f * eased) : (0.38f + 0.62f * eased));
				float halfW = baseSize * 0.09f * (1f - 0.35f * p);
				Visual3dGeo.horizontalGlowRing(pose, buf, sx, sy, sz, ringR, halfW, halfW * 1.4f,
						28, c1, c2, p * 0.5f, a * 0.9f);

				// Elongated soft glowing footprint pad oriented along step heading
				if (drawPad && !step.landing) {
					float fwdX = -Mth.sin(step.yawRad);
					float fwdZ = Mth.cos(step.yawRad);
					float rightX = -Mth.cos(step.yawRad);
					float rightZ = -Mth.sin(step.yawRad);
					float padLen = baseSize * 0.42f;
					float padWid = baseSize * 0.22f;
					int centerCol = WorldGeometry.withAlpha(Visual3dGeo.brighten(c1, 0.3f), a * 0.52f);
					int edgeCol = WorldGeometry.withAlpha(c1, 0f);
					int segs = 14;
					for (int i = 0; i < segs; i++) {
						float a0 = (float) (i * Math.PI * 2.0 / segs);
						float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
						float p0x = sx + rightX * (Mth.cos(a0) * padWid) + fwdX * (Mth.sin(a0) * padLen);
						float p0z = sz + rightZ * (Mth.cos(a0) * padWid) + fwdZ * (Mth.sin(a0) * padLen);
						float p1x = sx + rightX * (Mth.cos(a1) * padWid) + fwdX * (Mth.sin(a1) * padLen);
						float p1z = sz + rightZ * (Mth.cos(a1) * padWid) + fwdZ * (Mth.sin(a1) * padLen);
						Visual3dGeo.tri(pose, buf, sx, sy + 0.002f, sz, centerCol,
								p0x, sy + 0.002f, p0z, edgeCol,
								p1x, sy + 0.002f, p1z, edgeCol);
					}
				}
			}
		});
	}
}
