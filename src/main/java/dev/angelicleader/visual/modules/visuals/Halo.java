package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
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

/** Floating glowing gradient halo (nimb) above the player's head with gentle bobbing and spin. */
public class Halo extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.42, 0.20, 1.00, 0.02));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 0.06, 0.02, 0.20, 0.01));
	public final NumberSetting height = add(new NumberSetting("Height", 0.22, 0.05, 0.80, 0.02));
	public final NumberSetting bobbing = add(new NumberSetting("Bobbing", 0.05, 0.00, 0.20, 0.01));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.0, 0.0, 4.0, 0.1));
	public final NumberSetting tilt = add(new NumberSetting("Tilt", 0, -35, 35, 1, "°"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFE169).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFFFFF4B8).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting doubleRing = add(new BoolSetting("Double Ring", false));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private static final int SEGMENTS = 56;
	private static final float TWO_PI = (float) (Math.PI * 2.0);

	public Halo() {
		super("Halo", "Floating glowing gradient ring above your head", Category.VISUALS);
	}

	/** Pure-Java bobbing vertical offset at time {@code timeSec}. */
	public static float bobOffset(double timeSec, float amplitude) {
		return amplitude * (float) Math.sin(timeSec * 2.4);
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		double timeSec = System.currentTimeMillis() / 1000.0;
		float bob = bobOffset(timeSec, bobbing.floatValue());
		float yOffset = p.getBbHeight() + height.floatValue() + bob;

		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y + yOffset, pos.z - camera.pos.z);

		float r = radius.floatValue();
		float halfW = thickness.floatValue() * 0.5f;
		float glow = halfW * 1.9f;
		float alpha = opacity.floatValue() / 100f;
		int c1;
		int c2;
		if (rainbow.isEnabled()) {
			float hue = (float) ((timeSec * 0.22 * rainbowSpeed.get()) % 1.0);
			c1 = FxGeometry.rainbow(hue);
			c2 = FxGeometry.rainbow(hue + 0.25f);
		} else {
			c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
			c2 = secondColor.argb() | 0xFF000000;
		}
		float spin = spinSpeed.floatValue();
		float spinPhase = (float) ((timeSec * 0.35 * spin) % 1.0);
		float tiltRad = (float) Math.toRadians(tilt.get());
		float bodyYawRad = Mth.rotLerp(camera.cameraEntityPartialTicks, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
		float[] basis = OrbitRings.tiltedBasis(tiltRad, bodyYawRad);
		float ux = basis[0], uy = basis[1], uz = basis[2];
		float vx = basis[3], vy = basis[4], vz = basis[5];
		// Normal n = u x v
		float nx = uy * vz - uz * vy;
		float ny = uz * vx - ux * vz;
		float nz = ux * vy - uy * vx;
		boolean showDouble = doubleRing.isEnabled();

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Primary glowing halo disc with inner & outer neon bloom
			Visual3dGeo.glowRing(pose, buf, 0f, 0f, 0f, ux, uy, uz, vx, vy, vz, r, halfW, glow, SEGMENTS, c1, c2, spinPhase, alpha);

			// Subtle vertical luminous rim along ring normal so the halo stays crisp side-on
			float rimH = halfW * 0.85f;
			for (int i = 0; i < SEGMENTS; i++) {
				float t0 = i / (float) SEGMENTS;
				float t1 = (i + 1) / (float) SEGMENTS;
				float a0 = t0 * TWO_PI;
				float a1 = t1 * TWO_PI;
				float cos0 = Mth.cos(a0), sin0 = Mth.sin(a0);
				float cos1 = Mth.cos(a1), sin1 = Mth.sin(a1);
				float x0 = (ux * cos0 + vx * sin0) * r;
				float y0 = (uy * cos0 + vy * sin0) * r;
				float z0 = (uz * cos0 + vz * sin0) * r;
				float x1 = (ux * cos1 + vx * sin1) * r;
				float y1 = (uy * cos1 + vy * sin1) * r;
				float z1 = (uz * cos1 + vz * sin1) * r;

				int base0 = Visual3dGeo.waveGradient(c1, c2, t0 + spinPhase);
				int base1 = Visual3dGeo.waveGradient(c1, c2, t1 + spinPhase);
				int mid0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base0, 0.35f), alpha * 0.85f);
				int mid1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base1, 0.35f), alpha * 0.85f);
				int zero0 = WorldGeometry.withAlpha(base0, 0f);
				int zero1 = WorldGeometry.withAlpha(base1, 0f);

				Visual3dGeo.quad(pose, buf,
						x0, y0, z0, mid0,
						x1, y1, z1, mid1,
						x1 + nx * rimH, y1 + ny * rimH, z1 + nz * rimH, zero1,
						x0 + nx * rimH, y0 + ny * rimH, z0 + nz * rimH, zero0);
				Visual3dGeo.quad(pose, buf,
						x0 - nx * rimH, y0 - ny * rimH, z0 - nz * rimH, zero0,
						x1 - nx * rimH, y1 - ny * rimH, z1 - nz * rimH, zero1,
						x1, y1, z1, mid1,
						x0, y0, z0, mid0);
			}

			// Optional elevated counter-spinning companion halo ring
			if (showDouble) {
				float sep = Math.max(0.06f, halfW * 2.4f);
				Visual3dGeo.glowRing(pose, buf,
						nx * sep, ny * sep, nz * sep,
						ux, uy, uz, vx, vy, vz,
						r * 0.72f, halfW * 0.65f, glow * 0.7f, 44, c2, c1, -spinPhase * 1.4f, alpha * 0.68f);
			}
		});
	}
}
