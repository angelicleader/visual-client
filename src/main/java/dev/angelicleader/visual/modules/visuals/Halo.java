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
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFE169).visibleWhen(() -> !useAccent.isEnabled()));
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
		int c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int c2 = Visual3dGeo.brighten(c1, 0.55f);
		float spinPhase = (float) ((timeSec * 0.35) % 1.0);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			// Primary horizontal glowing halo disc with inner & outer neon bloom
			Visual3dGeo.horizontalGlowRing(pose, buf, 0f, 0f, 0f, r, halfW, glow, SEGMENTS, c1, c2, spinPhase, alpha);

			// Subtle vertical luminous rim so the halo stays crisp and dimensional even when viewed side-on
			float rimH = halfW * 0.85f;
			for (int i = 0; i < SEGMENTS; i++) {
				float t0 = i / (float) SEGMENTS;
				float t1 = (i + 1) / (float) SEGMENTS;
				float a0 = t0 * TWO_PI;
				float a1 = t1 * TWO_PI;
				float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
				float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;

				int base0 = Visual3dGeo.waveGradient(c1, c2, t0 + spinPhase);
				int base1 = Visual3dGeo.waveGradient(c1, c2, t1 + spinPhase);
				int mid0 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base0, 0.35f), alpha * 0.85f);
				int mid1 = WorldGeometry.withAlpha(Visual3dGeo.brighten(base1, 0.35f), alpha * 0.85f);
				int zero0 = WorldGeometry.withAlpha(base0, 0f);
				int zero1 = WorldGeometry.withAlpha(base1, 0f);

				Visual3dGeo.quad(pose, buf, x0, 0f, z0, mid0, x1, 0f, z1, mid1, x1, rimH, z1, zero1, x0, rimH, z0, zero0);
				Visual3dGeo.quad(pose, buf, x0, -rimH, z0, zero0, x1, -rimH, z1, zero1, x1, 0f, z1, mid1, x0, 0f, z0, mid0);
			}
		});
	}
}
