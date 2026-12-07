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
import org.joml.Vector3f;

/** Twin tilted Saturn-style glowing orbital rings rotating smoothly around the player. */
public class OrbitRings extends Module {
	public final NumberSetting ringCount = add(new NumberSetting("Ring Count", 2, 1, 3, 1));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.95, 0.50, 2.00, 0.05));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 1.0, 0.4, 2.5, 0.1));
	public final NumberSetting heightOffset = add(new NumberSetting("Height Offset", 0.0, -0.6, 0.8, 0.05));
	public final NumberSetting tilt = add(new NumberSetting("Tilt", 28, 5, 75, 1, "°"));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.2, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 75, 10, 100, 5, "%"));
	public final BoolSetting orbNodes = add(new BoolSetting("Orb Nodes", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting first = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting second = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private static final int SEGMENTS = 64;
	private static final float TWO_PI = (float) (Math.PI * 2.0);

	public OrbitRings() {
		super("Orbit Rings", "Twin tilted glowing Saturn-style rings around you", Category.VISUALS);
	}

	/**
	 * Computes an orthonormal tilted ring basis {@code {ux, uy, uz, vx, vy, vz}}:
	 * first tilted by {@code tiltRad} around X, then spun by {@code yawRad} around Y.
	 */
	public static float[] tiltedBasis(float tiltRad, float yawRad) {
		float cy = (float) Math.cos(yawRad), sy = (float) Math.sin(yawRad);
		float ct = (float) Math.cos(tiltRad), st = (float) Math.sin(tiltRad);
		// U = rotY(yaw) * (1, 0, 0) = (cy, 0, -sy)
		float ux = cy, uy = 0f, uz = -sy;
		// V = rotY(yaw) * (0, st, ct) = (sy * ct, st, cy * ct)
		float vx = sy * ct, vy = st, vz = cy * ct;
		return new float[]{ux, uy, uz, vx, vy, vz};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		double timeSec = System.currentTimeMillis() / 1000.0;
		int count = ringCount.intValue();
		float r = radius.floatValue();
		float thickMul = thickness.floatValue();
		float tiltRad = tilt.floatValue() * Mth.DEG_TO_RAD;
		float spd = speed.floatValue();
		float alpha = opacity.floatValue() / 100f;
		int c1;
		int c2;
		if (rainbow.isEnabled()) {
			float hue = (float) ((timeSec * 0.22 * rainbowSpeed.get()) % 1.0);
			c1 = FxGeometry.rainbow(hue);
			c2 = FxGeometry.rainbow(hue + 0.30f);
		} else {
			c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), first.argb());
			c2 = second.argb() | 0xFF000000;
		}
		boolean showOrbs = orbNodes.isEnabled();
		Vector3f camRight = Visual3dGeo.cameraRight(camera);
		Vector3f camUp = Visual3dGeo.cameraUp(camera);

		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y + p.getBbHeight() * 0.52f + heightOffset.floatValue(), pos.z - camera.pos.z);

		float yawA = (float) (timeSec * spd * 0.85);
		float yawB = (float) (-timeSec * spd * 0.72 + Math.PI * 0.5);
		float yawC = (float) (timeSec * spd * 0.58 + Math.PI * 0.25);
		float[] basisA = tiltedBasis(tiltRad, yawA);
		float[] basisB = tiltedBasis(-tiltRad, yawB);
		float[] basisC = tiltedBasis(tiltRad * 1.45f, yawC);
		float phaseA = (float) ((timeSec * spd * 0.4) % 1.0);
		float phaseB = (float) ((-timeSec * spd * 0.35) % 1.0);
		float phaseC = (float) ((timeSec * spd * 0.48 + 0.5) % 1.0);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Ring 1
			Visual3dGeo.glowRing(pose, buf, 0f, 0f, 0f,
					basisA[0], basisA[1], basisA[2], basisA[3], basisA[4], basisA[5],
					r, 0.022f * thickMul, 0.065f * thickMul, SEGMENTS, c1, c2, phaseA, alpha);
			if (showOrbs) {
				emitRingOrbs(pose, buf, basisA, r, (float) (timeSec * spd * 1.9), c1, c2, alpha, camRight, camUp);
			}
			// Ring 2 (slightly different radius for clean depth separation)
			if (count >= 2) {
				Visual3dGeo.glowRing(pose, buf, 0f, 0f, 0f,
						basisB[0], basisB[1], basisB[2], basisB[3], basisB[4], basisB[5],
						r * 1.06f, 0.020f * thickMul, 0.062f * thickMul, SEGMENTS, c2, c1, phaseB, alpha * 0.92f);
				if (showOrbs) {
					emitRingOrbs(pose, buf, basisB, r * 1.06f, (float) (-timeSec * spd * 1.6 + 1.1), c2, c1, alpha, camRight, camUp);
				}
			}
			// Ring 3 (outer steep gyroscope ring)
			if (count >= 3) {
				Visual3dGeo.glowRing(pose, buf, 0f, 0f, 0f,
						basisC[0], basisC[1], basisC[2], basisC[3], basisC[4], basisC[5],
						r * 1.14f, 0.018f * thickMul, 0.056f * thickMul, SEGMENTS, c1, c2, phaseC, alpha * 0.84f);
				if (showOrbs) {
					emitRingOrbs(pose, buf, basisC, r * 1.14f, (float) (timeSec * spd * 1.45 + 2.2), c1, c2, alpha * 0.9f, camRight, camUp);
				}
			}
		});
	}

	private static void emitRingOrbs(PoseStack.Pose pose, VertexConsumer buf, float[] basis,
			float r, float orbitAngle, int c1, int c2, float alpha, Vector3f camRight, Vector3f camUp) {
		for (int i = 0; i < 2; i++) {
			float a = orbitAngle + i * (float) Math.PI;
			float ca = Mth.cos(a), sa = Mth.sin(a);
			float ox = (basis[0] * ca + basis[3] * sa) * r;
			float oy = (basis[1] * ca + basis[4] * sa) * r;
			float oz = (basis[2] * ca + basis[5] * sa) * r;
			int col = i == 0 ? c1 : c2;
			Visual3dGeo.glowOrb(pose, buf, ox, oy, oz, camRight, camUp, 0.14f, col, alpha * 0.72f, 10);
			emitNodeDiamond(pose, buf, ox, oy, oz, 0.055f, orbitAngle * 2f, col, alpha);
		}
	}

	private static void emitNodeDiamond(PoseStack.Pose pose, VertexConsumer buf,
			float ox, float oy, float oz, float rad, float rot, int color, float alpha) {
		int top = WorldGeometry.withAlpha(Visual3dGeo.brighten(color, 0.6f), alpha);
		int mid = WorldGeometry.withAlpha(color, alpha * 0.92f);
		float[] vx = new float[4];
		float[] vz = new float[4];
		for (int i = 0; i < 4; i++) {
			float a = rot + i * (float) (Math.PI * 0.5);
			vx[i] = ox + Mth.cos(a) * rad;
			vz[i] = oz + Mth.sin(a) * rad;
		}
		for (int i = 0; i < 4; i++) {
			int next = (i + 1) & 3;
			Visual3dGeo.tri(pose, buf, ox, oy + rad * 1.3f, oz, top, vx[i], oy, vz[i], mid, vx[next], oy, vz[next], mid);
			Visual3dGeo.tri(pose, buf, ox, oy - rad * 1.3f, oz, mid, vx[next], oy, vz[next], mid, vx[i], oy, vz[i], mid);
		}
	}
}
