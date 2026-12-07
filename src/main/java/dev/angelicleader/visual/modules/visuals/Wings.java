package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Animated translucent layered gradient wings attached to the player's back. */
public class Wings extends Module {
	public final NumberSetting span = add(new NumberSetting("Span", 1.10, 0.50, 2.20, 0.05));
	public final NumberSetting flapSpeed = add(new NumberSetting("Flap Speed", 1.2, 0.2, 4.0, 0.1));
	public final NumberSetting flapAmplitude = add(new NumberSetting("Flap Depth", 1.0, 0.0, 2.0, 0.1));
	public final NumberSetting layers = add(new NumberSetting("Layers", 3, 1, 3, 1));
	public final NumberSetting yOffset = add(new NumberSetting("Height Offset", 0.0, -0.4, 0.5, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 75, 10, 100, 5, "%"));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting first = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting second = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting dynamicFlap = add(new BoolSetting("Dynamic Activity", true));
	public final BoolSetting hideSneaking = add(new BoolSetting("Hide Sneaking", false));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private double flapPhase;
	private float smoothedActivity = 1f;
	private long lastFrameNs;

	public Wings() {
		super("Wings", "Animated translucent layered gradient wings on your back", Category.VISUALS);
	}

	/** Pure-Java movement activity multiplier: faster flapping when flying, jumping, or moving. */
	public static float activityMultiplier(boolean onGround, boolean flying, boolean sprinting, double horizSpeed) {
		if (flying) {
			return 2.6f;
		}
		if (!onGround) {
			return 2.15f;
		}
		if (sprinting || horizSpeed > 0.14) {
			return 1.65f;
		}
		if (horizSpeed > 0.02) {
			return 1.3f;
		}
		return 1.0f;
	}

	@Override
	protected void onDisable() {
		lastFrameNs = 0L;
		smoothedActivity = 1f;
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || (camera.isFirstPerson && !firstPerson.isEnabled())
				|| (hideSneaking.isEnabled() && p.isCrouching())) {
			return;
		}

		long nowNs = System.nanoTime();
		double dt = lastFrameNs == 0L ? 0.016 : Math.min(0.05, Math.max(0.0, (nowNs - lastFrameNs) / 1.0e9));
		lastFrameNs = nowNs;

		Vec3 vel = p.getDeltaMovement();
		double horizSpeed = Math.hypot(vel.x, vel.z);
		boolean flying = p.getAbilities().flying || p.isFallFlying();
		float targetAct = dynamicFlap.isEnabled()
				? activityMultiplier(p.onGround(), flying, p.isSprinting(), horizSpeed)
				: 1.0f;
		smoothedActivity += (targetAct - smoothedActivity) * (float) Math.min(1.0, dt * 6.0);
		flapPhase += dt * flapSpeed.get() * smoothedActivity * 2.8;

		float pt = camera.cameraEntityPartialTicks;
		Vec3 pos = p.getPosition(pt);
		float bodyYaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
		float rad = bodyYaw * Mth.DEG_TO_RAD;

		// Player basis in XZ: forward = (-sin, cos), back = (sin, -cos), right = (-cos, -sin)
		float backX = Mth.sin(rad);
		float backZ = -Mth.cos(rad);
		float rightX = -Mth.cos(rad);
		float rightZ = -Mth.sin(rad);

		float shoulderY = (p.isCrouching() ? 1.02f : 1.28f) + yOffset.floatValue();
		float wingSpan = span.floatValue();
		float amp = flapAmplitude.floatValue();
		int layerCount = layers.intValue();
		float alpha = opacity.floatValue() / 100f;
		int c1;
		int c2;
		if (rainbow.isEnabled()) {
			float hue = (float) (((System.currentTimeMillis() / 1000.0) * 0.22 * rainbowSpeed.get()) % 1.0);
			c1 = FxGeometry.rainbow(hue);
			c2 = FxGeometry.rainbow(hue + 0.28f);
		} else {
			c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), first.argb());
			c2 = second.argb() | 0xFF000000;
		}
		float phase = (float) flapPhase;

		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x + backX * 0.14f, pos.y - camera.pos.y + shoulderY, pos.z - camera.pos.z + backZ * 0.14f);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Render symmetrical left (-1) and right (+1) layered wings
			drawWingSide(pose, buf, 1f, rightX, rightZ, backX, backZ, wingSpan, phase, amp, layerCount, c1, c2, alpha);
			drawWingSide(pose, buf, -1f, rightX, rightZ, backX, backZ, wingSpan, phase, amp, layerCount, c1, c2, alpha);
		});
	}

	private static void drawWingSide(PoseStack.Pose pose, VertexConsumer buf, float side,
			float rightX, float rightZ, float backX, float backZ,
			float wingSpan, float phase, float flapAmp, int layerCount, int c1, int c2, float alpha) {
		// Upper primary wing membrane (6 smooth arched segments with root-to-tip flap lag)
		emitWingRibbon(pose, buf, side, rightX, rightZ, backX, backZ, wingSpan, phase, flapAmp, 0f,
				0.0f, 0.34f, -0.34f, 0.18f, 0.0f, c1, c2, alpha * 0.92f, 6);

		// Overlapping mid-feathers layer (swept slightly further back and lower for 3D depth)
		if (layerCount >= 2) {
			emitWingRibbon(pose, buf, side, rightX, rightZ, backX, backZ, wingSpan * 0.84f, phase - 0.28f, flapAmp, 0.06f,
					-0.08f, 0.22f, -0.52f, 0.26f, 0.04f, c1, c2, alpha * 0.68f, 5);
		}

		// Lower secondary trailing wing plumes
		if (layerCount >= 3) {
			emitWingRibbon(pose, buf, side, rightX, rightZ, backX, backZ, wingSpan * 0.56f, phase - 0.52f, flapAmp, 0.11f,
					-0.22f, 0.06f, -0.68f, 0.30f, 0.08f, c2, c1, alpha * 0.52f, 4);
		}
	}

	private static void emitWingRibbon(PoseStack.Pose pose, VertexConsumer buf, float side,
			float rightX, float rightZ, float backX, float backZ,
			float wingSpan, float phase, float flapAmp, float backOffset,
			float yRoot, float yPeak, float yTipDrop, float sweepBack, float phaseDelay,
			int c1, int c2, float alpha, int segments) {
		for (int i = 0; i < segments; i++) {
			float t0 = i / (float) segments;
			float t1 = (i + 1) / (float) segments;

			float[] top0 = wingPoint(t0, true, side, rightX, rightZ, backX, backZ, wingSpan, phase - t0 * 0.45f - phaseDelay, flapAmp, backOffset, yRoot, yPeak, yTipDrop, sweepBack);
			float[] bot0 = wingPoint(t0, false, side, rightX, rightZ, backX, backZ, wingSpan, phase - t0 * 0.45f - phaseDelay, flapAmp, backOffset, yRoot, yPeak, yTipDrop, sweepBack);
			float[] top1 = wingPoint(t1, true, side, rightX, rightZ, backX, backZ, wingSpan, phase - t1 * 0.45f - phaseDelay, flapAmp, backOffset, yRoot, yPeak, yTipDrop, sweepBack);
			float[] bot1 = wingPoint(t1, false, side, rightX, rightZ, backX, backZ, wingSpan, phase - t1 * 0.45f - phaseDelay, flapAmp, backOffset, yRoot, yPeak, yTipDrop, sweepBack);

			int col0 = WorldGeometry.lerpColor(c1, c2, t0);
			int col1 = WorldGeometry.lerpColor(c1, c2, t1);
			float tipFade0 = 1f - 0.25f * t0 * t0;
			float tipFade1 = 1f - 0.25f * t1 * t1;

			int leading0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(col0, 0.35f), alpha * tipFade0);
			int leading1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(col1, 0.35f), alpha * tipFade1);
			int trailing0 = WorldGeometry.withAlpha(col0, alpha * 0.16f * tipFade0);
			int trailing1 = WorldGeometry.withAlpha(col1, alpha * 0.16f * tipFade1);

			// Main translucent gradient feather panel
			Visual3dGeo.quad(pose, buf,
					top0[0], top0[1], top0[2], leading0,
					top1[0], top1[1], top1[2], leading1,
					bot1[0], bot1[1], bot1[2], trailing1,
					bot0[0], bot0[1], bot0[2], trailing0);

			// Subtle glowing highlight strip along the leading upper wing ridge
			float mid0x = Mth.lerp(0.18f, top0[0], bot0[0]);
			float mid0y = Mth.lerp(0.18f, top0[1], bot0[1]);
			float mid0z = Mth.lerp(0.18f, top0[2], bot0[2]);
			float mid1x = Mth.lerp(0.18f, top1[0], bot1[0]);
			float mid1y = Mth.lerp(0.18f, top1[1], bot1[1]);
			float mid1z = Mth.lerp(0.18f, top1[2], bot1[2]);
			int ridgeGlow0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(col0, 0.6f), alpha * 0.7f * tipFade0);
			int ridgeGlow1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(col1, 0.6f), alpha * 0.7f * tipFade1);
			int midZero0 = WorldGeometry.withAlpha(col0, 0f);
			int midZero1 = WorldGeometry.withAlpha(col1, 0f);
			Visual3dGeo.quad(pose, buf,
					top0[0], top0[1], top0[2], ridgeGlow0,
					top1[0], top1[1], top1[2], ridgeGlow1,
					mid1x, mid1y, mid1z, midZero1,
					mid0x, mid0y, mid0z, midZero0);
		}
	}

	private static float[] wingPoint(float t, boolean upperEdge, float side,
			float rightX, float rightZ, float backX, float backZ,
			float wingSpan, float localPhase, float flapAmp, float backOffset,
			float yRoot, float yPeak, float yTipDrop, float sweepBack) {
		// Flap sweeps wing backward and forward around the shoulder hinge
		float flapAngle = 0.24f + 0.34f * flapAmp * Mth.sin(localPhase);
		float cosFlap = Mth.cos(flapAngle);
		float sinFlap = Mth.sin(flapAngle);

		// Distance along wing chord from spine root to tip
		float outDist = 0.06f + t * wingSpan;
		// Arched upper silhouette: rises to yPeak around t=0.45, then sweeps gently down to tip
		float arch = (float) Math.sin(t * Math.PI * 0.88) * yPeak + t * t * yTipDrop * 0.35f;
		// Feather height tapers cleanly toward the wingtip
		float chordHeight = wingSpan * (0.48f * (1f - 0.72f * t * t) + 0.06f);
		float y = yRoot + arch + (upperEdge ? 0f : -chordHeight);

		// Rotate outDist in the (side*right, back) plane by flapAngle
		float lateral = outDist * cosFlap * side;
		float back = backOffset + outDist * (sinFlap + sweepBack * t) + (upperEdge ? 0f : 0.06f * (1f - 0.5f * t));

		float wx = rightX * lateral + backX * back;
		float wz = rightZ * lateral + backZ * back;
		return new float[]{wx, y, wz};
	}
}
