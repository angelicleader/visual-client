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

/**
 * Spiraling double-helix glowing 3D ember & flame vortex rising continuously around the player.
 */
public class FireAura extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.72, 0.35, 1.6, 0.05));
	public final NumberSetting height = add(new NumberSetting("Height", 2.0, 0.8, 3.2, 0.1));
	public final NumberSetting count = add(new NumberSetting("Ember Count", 24, 8, 64, 2));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.3, 3.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", false));
	public final ColorSetting coreColor = add(new ColorSetting("Core Color", 0xFFFFB84D).visibleWhen(() -> !useAccent.isEnabled()));
	public final ColorSetting tipColor = add(new ColorSetting("Tip Color", 0xFFFF3D5A));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private static final int RIBBON_STEPS = 44;
	private static final float TURNS = 2.15f;

	public FireAura() {
		super("Fire Aura", "Spiraling double-helix ember vortex around you", Category.VISUALS);
	}

	/**
	 * Pure-Java helix point calculation: returns {x, y, z} local offset around player feet
	 * for normalized vertical progress {@code t} in [0, 1].
	 */
	public static float[] helixPoint(float t, int strand, float baseRadius, float totalHeight, float phaseRad) {
		float clamped = Math.max(0f, Math.min(1f, t));
		// Taper gracefully at base and crown so the vortex breathes organically
		float radiusScale = 0.72f + 0.32f * (float) Math.sin(clamped * Math.PI);
		float r = baseRadius * radiusScale;
		float angle = clamped * TURNS * (float) (Math.PI * 2.0) + phaseRad + strand * (float) Math.PI;
		return new float[]{
				(float) Math.cos(angle) * r,
				clamped * totalHeight,
				(float) Math.sin(angle) * r
		};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y + 0.05, pos.z - camera.pos.z);

		float r = radius.floatValue();
		float h = height.floatValue();
		int embers = count.intValue();
		float spd = speed.floatValue();
		float alpha = opacity.floatValue() / 100f;
		int cCore = FxGeometry.resolveColor(useAccent.isEnabled(), coreColor.argb());
		int cTip = tipColor.argb() | 0xFF000000;

		double timeSec = (System.currentTimeMillis() % 360_000L) / 1000.0;
		float phaseRad = (float) (timeSec * spd * 2.4);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// 1. Twin spiraling translucent flame ribbons
			for (int strand = 0; strand < 2; strand++) {
				for (int i = 0; i < RIBBON_STEPS; i++) {
					float t0 = i / (float) RIBBON_STEPS;
					float t1 = (i + 1) / (float) RIBBON_STEPS;
					float[] p0 = helixPoint(t0, strand, r, h, phaseRad);
					float[] p1 = helixPoint(t1, strand, r, h, phaseRad);

					float env0 = Mth.sin(t0 * (float) Math.PI);
					float env1 = Mth.sin(t1 * (float) Math.PI);
					int col0 = WorldGeometry.lerpColor(cCore, cTip, t0);
					int col1 = WorldGeometry.lerpColor(cCore, cTip, t1);

					float halfW = 0.022f + 0.018f * env0;
					FxGeometry.beam(pose, buf, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], halfW,
							WorldGeometry.withAlpha(col0, alpha * 0.45f * env0),
							WorldGeometry.withAlpha(col1, alpha * 0.45f * env1));
				}
			}

			// 2. Rising glowing 3D embers/sparks orbiting around both strands
			for (int i = 0; i < embers; i++) {
				int strand = i & 1;
				float seed = i / (float) embers;
				float t = (float) ((seed + timeSec * spd * 0.38) % 1.0);
				float[] pt = helixPoint(t, strand, r, h, phaseRad);

				// Subtle organic radial & vertical shimmer per ember
				float flutter = (float) Math.sin(timeSec * 5.2 + i * 2.13);
				float radialJitter = 1.0f + 0.14f * flutter;
				float ex = pt[0] * radialJitter;
				float ey = pt[1] + 0.04f * Mth.cos((float) (timeSec * 4.0 + i));
				float ez = pt[2] * radialJitter;

				float env = Mth.sin(t * (float) Math.PI);
				float emberSize = (0.042f + 0.028f * ((i * 7) % 5) / 4f) * (0.55f + 0.45f * env);
				int emberCol = WorldGeometry.lerpColor(cCore, cTip, t);
				int brightCol = WorldGeometry.lerpColor(emberCol, 0xFFFFFFFF, 0.35f * (1f - t));

				int topC = WorldGeometry.withAlpha(brightCol, alpha * env);
				int botC = WorldGeometry.withAlpha(emberCol, alpha * 0.7f * env);
				float spin = (float) (timeSec * 3.8 + i * 1.1);
				FxGeometry.diamond(pose, buf, ex, ey, ez, emberSize, spin, topC, botC);
			}
		});
	}
}
