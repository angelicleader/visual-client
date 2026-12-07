package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Iconic animated 3D visual indicator around the current target (Jello Ring, Ghosts, or Crown). */
public class TargetEsp extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Jello Ring", "Jello Ring", "Ghosts", "Crown"));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.70, 0.30, 1.80, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.2, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !useAccent.isEnabled()));

	private static final int RING_SEGMENTS = 52;
	private static final float TWO_PI = (float) (Math.PI * 2.0);

	public TargetEsp() {
		super("Target ESP", "Animated 3D effect around the current target", Category.VISUALS);
	}

	/** Normalized vertical height fraction {@code [0.08, 0.92]} of the Jello ring at {@code timeSec}. */
	public static float jelloHeightFraction(double timeSec, double speed) {
		return 0.5f + 0.42f * (float) Math.sin(timeSec * speed * 2.4);
	}

	/** Local offset {@code [x, y, z]} of orbiting ghost {@code index} (0..2) around a target. */
	public static float[] ghostOffset(double timeSec, double speed, int index, float r, float entityHeight) {
		double angle = timeSec * speed * 2.6 + index * (Math.PI * 2.0 / 3.0);
		double yWave = Math.sin(timeSec * speed * 1.9 + index * 2.1);
		float x = (float) (Math.cos(angle) * r);
		float z = (float) (Math.sin(angle) * r);
		float y = entityHeight * (0.5f + 0.34f * (float) yWave);
		return new float[]{x, y, z};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		VisualClient vc = VisualClient.get();
		Minecraft mc = Minecraft.getInstance();
		if (vc == null || mc.player == null) {
			return;
		}
		LivingEntity target = vc.targets().getTarget();
		if (target == null || target == mc.player || target.isRemoved() || target.isInvisible()) {
			return;
		}

		Vec3 pos = target.getPosition(camera.cameraEntityPartialTicks);
		Vec3 cam = camera.pos;
		float r = Math.max(radius.floatValue(), target.getBbWidth() * 0.65f);
		float h = Math.max(0.5f, target.getBbHeight());
		float spd = speed.floatValue();
		float alpha = opacity.floatValue() / 100f;
		int c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int c2 = Visual3dGeo.brighten(c1, 0.42f);
		double timeSec = System.currentTimeMillis() / 1000.0;

		PoseStack ps = new PoseStack();
		ps.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);

		String currentMode = mode.get();
		if (currentMode.equalsIgnoreCase("Jello Ring")) {
			submitJelloRing(collector, ps, r, h, spd, alpha, c1, c2, timeSec);
		} else if (currentMode.equalsIgnoreCase("Ghosts")) {
			submitGhosts(collector, ps, camera, r, h, spd, alpha, c1, c2, timeSec);
		} else {
			submitCrown(collector, ps, r, h, spd, alpha, c1, c2, timeSec);
		}
	}

	private static void submitJelloRing(SubmitNodeCollector collector, PoseStack ps,
			float r, float h, float spd, float alpha, int c1, int c2, double timeSec) {
		double phaseArg = timeSec * spd * 2.4;
		float yCenter = h * (0.5f + 0.42f * (float) Math.sin(phaseArg));
		float velocitySign = (float) Math.cos(phaseArg); // positive = rising, negative = falling
		float trailDir = -velocitySign; // glow ribbon trails behind movement direction
		float ribbonSpan = h * (0.16f + 0.24f * Math.abs(velocitySign));
		float gradPhase = (float) ((timeSec * spd * 0.45) % 1.0);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Smooth trailing vertical aurora skirt
			for (int i = 0; i < RING_SEGMENTS; i++) {
				float t0 = i / (float) RING_SEGMENTS;
				float t1 = (i + 1) / (float) RING_SEGMENTS;
				float a0 = t0 * TWO_PI;
				float a1 = t1 * TWO_PI;
				float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
				float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;

				int base0 = Visual3dGeo.waveGradient(c1, c2, t0 + gradPhase);
				int base1 = Visual3dGeo.waveGradient(c1, c2, t1 + gradPhase);
				int ridge0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base0, 0.35f), alpha);
				int ridge1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base1, 0.35f), alpha);
				int tail0 = WorldGeometry.withAlpha(base0, 0f);
				int tail1 = WorldGeometry.withAlpha(base1, 0f);
				int lead0 = WorldGeometry.withAlpha(base0, 0f);
				int lead1 = WorldGeometry.withAlpha(base1, 0f);

				float yTrail = Mth.clamp(yCenter + trailDir * ribbonSpan, 0.02f, h + 0.08f);
				float yLead = Mth.clamp(yCenter - trailDir * (h * 0.05f), 0.01f, h + 0.1f);

				Visual3dGeo.quad(pose, buf,
						x0, yCenter, z0, ridge0,
						x1, yCenter, z1, ridge1,
						x1, yTrail, z1, tail1,
						x0, yTrail, z0, tail0);
				Visual3dGeo.quad(pose, buf,
						x0, yLead, z0, lead0,
						x1, yLead, z1, lead1,
						x1, yCenter, z1, ridge1,
						x0, yCenter, z0, ridge0);
			}

			// Crisp horizontal glowing halo ring right on the wave crest
			Visual3dGeo.horizontalGlowRing(pose, buf, 0f, yCenter, 0f, r, 0.022f, 0.075f,
					RING_SEGMENTS, c1, c2, gradPhase, alpha * 0.95f);
		});
	}

	private static void submitGhosts(SubmitNodeCollector collector, PoseStack ps, CameraRenderState camera,
			float r, float h, float spd, float alpha, int c1, int c2, double timeSec) {
		Vector3f right = Visual3dGeo.cameraRight(camera);
		Vector3f up = Visual3dGeo.cameraUp(camera);
		int trailSteps = 14;
		double trailDt = 0.032;

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			for (int g = 0; g < 3; g++) {
				int ghostColor = Visual3dGeo.waveGradient(c1, c2, g / 3f + (float) (timeSec * 0.25));
				float[] head = ghostOffset(timeSec, spd, g, r, h);

				// Trailing glowing wisp orbs along past helix positions
				for (int s = trailSteps; s >= 1; s--) {
					float frac = 1f - (s / (float) (trailSteps + 1));
					float[] tp = ghostOffset(timeSec - s * trailDt, spd, g, r, h);
					float orbR = 0.045f + 0.095f * frac * frac;
					Visual3dGeo.glowOrb(pose, buf, tp[0], tp[1], tp[2], right, up, orbR, ghostColor, alpha * 0.58f * frac * frac, 10);
				}

				// Soft halo around wisp head
				Visual3dGeo.glowOrb(pose, buf, head[0], head[1], head[2], right, up, 0.22f, ghostColor, alpha * 0.55f, 12);

				// Spinning 3D glowing diamond (octahedron) wisp head
				emitShiftedDiamond(pose, buf, head[0], head[1], head[2], 0.095f, 1.45f,
						(float) (timeSec * spd * 3.5 + g * 2.0), ghostColor, alpha);
			}
		});
	}

	private static void emitShiftedDiamond(PoseStack.Pose pose, VertexConsumer buf,
			float ox, float oy, float oz, float rad, float yScale, float rotY, int color, float alpha) {
		int top = WorldGeometry.withAlpha(Visual3dGeo.brighten(color, 0.55f), alpha);
		int mid = WorldGeometry.withAlpha(color, alpha * 0.9f);
		int bot = WorldGeometry.withAlpha(Visual3dGeo.brighten(color, 0.2f), alpha * 0.7f);
		float h = rad * yScale;
		float[] vx = new float[4];
		float[] vz = new float[4];
		for (int i = 0; i < 4; i++) {
			float a = rotY + i * (float) (Math.PI * 0.5);
			vx[i] = ox + Mth.cos(a) * rad;
			vz[i] = oz + Mth.sin(a) * rad;
		}
		for (int i = 0; i < 4; i++) {
			int next = (i + 1) & 3;
			Visual3dGeo.tri(pose, buf, ox, oy + h, oz, top, vx[i], oy, vz[i], mid, vx[next], oy, vz[next], mid);
			Visual3dGeo.tri(pose, buf, ox, oy - h, oz, bot, vx[next], oy, vz[next], mid, vx[i], oy, vz[i], mid);
		}
	}

	private static void submitCrown(SubmitNodeCollector collector, PoseStack ps,
			float r, float h, float spd, float alpha, int c1, int c2, double timeSec) {
		float crownY = h + 0.24f + 0.045f * (float) Math.sin(timeSec * spd * 2.5);
		float crownR = r * 0.68f;
		float rot = (float) (timeSec * spd * 1.4);
		float gradPhase = (float) ((timeSec * spd * 0.35) % 1.0);
		int peaks = 6;

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Glowing floating halo base ring
			Visual3dGeo.horizontalGlowRing(pose, buf, 0f, crownY, 0f, crownR, 0.03f, 0.085f,
					RING_SEGMENTS, c1, c2, gradPhase, alpha);

			// Spinning vertical crown band with 6 stylized luminous peaks
			float baseH = 0.06f;
			float peakH = 0.21f;
			for (int i = 0; i < RING_SEGMENTS; i++) {
				float t0 = i / (float) RING_SEGMENTS;
				float t1 = (i + 1) / (float) RING_SEGMENTS;
				float a0 = rot + t0 * TWO_PI;
				float a1 = rot + t1 * TWO_PI;

				float p0 = crownProfile(t0 * peaks);
				float p1 = crownProfile(t1 * peaks);
				float yTop0 = crownY + baseH + p0 * (peakH - baseH);
				float yTop1 = crownY + baseH + p1 * (peakH - baseH);

				float x0 = Mth.cos(a0) * crownR, z0 = Mth.sin(a0) * crownR;
				float x1 = Mth.cos(a1) * crownR, z1 = Mth.sin(a1) * crownR;

				int baseCol0 = Visual3dGeo.waveGradient(c1, c2, t0 + gradPhase);
				int baseCol1 = Visual3dGeo.waveGradient(c1, c2, t1 + gradPhase);
				int bot0 = WorldGeometry.withAlpha(baseCol0, alpha * 0.85f);
				int bot1 = WorldGeometry.withAlpha(baseCol1, alpha * 0.85f);
				int top0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(baseCol0, 0.45f), alpha * (0.35f + 0.55f * p0));
				int top1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(baseCol1, 0.45f), alpha * (0.35f + 0.55f * p1));

				Visual3dGeo.quad(pose, buf,
						x0, crownY, z0, bot0,
						x1, crownY, z1, bot1,
						x1, yTop1, z1, top1,
						x0, yTop0, z0, top0);
			}
		});
	}

	private static float crownProfile(float peakCoord) {
		float frac = peakCoord - (float) Math.floor(peakCoord);
		// Sharp triangular crown spire centered at frac = 0.5
		float dist = Math.abs(frac - 0.5f) * 2f;
		float spire = Math.max(0f, 1f - dist);
		return spire * spire;
	}
}
