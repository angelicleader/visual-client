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
 * Floating 3D rotating octahedron crystals/gems orbiting smoothly around the player with bobbing,
 * self-spin, and gradient faces.
 */
public class OrbitGems extends Module {
	public final NumberSetting count = add(new NumberSetting("Count", 5, 1, 12, 1));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.95, 0.45, 2.0, 0.05));
	public final NumberSetting heightOffset = add(new NumberSetting("Height Offset", 0.0, -0.6, 0.8, 0.05));
	public final NumberSetting bobHeight = add(new NumberSetting("Bob Amplitude", 0.16, 0.0, 0.44, 0.02));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1));
	public final NumberSetting gemSize = add(new NumberSetting("Gem Size", 0.14, 0.06, 0.30, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 15, 100, 5, "%"));
	public final BoolSetting showAura = add(new BoolSetting("Outer Aura", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting firstColor = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	public OrbitGems() {
		super("Orbit Gems", "Floating rotating 3D crystal gems orbiting around you", Category.VISUALS);
	}

	/**
	 * Pure-Java orbital position math: returns local {@code {x, y, z}} around the player's feet
	 * for crystal {@code index} of {@code totalCount}.
	 */
	public static double[] gemOffset(int index, int totalCount, double orbitRadius,
			double timeSec, double orbitSpeed, double baseHeight) {
		return gemOffset(index, totalCount, orbitRadius, timeSec, orbitSpeed, baseHeight, 0.16);
	}

	/** Pure-Java orbital position math with configurable vertical bobbing amplitude. */
	public static double[] gemOffset(int index, int totalCount, double orbitRadius,
			double timeSec, double orbitSpeed, double baseHeight, double bobAmp) {
		int n = Math.max(1, totalCount);
		double theta = (2.0 * Math.PI * index) / n + timeSec * orbitSpeed * 1.45;
		double x = Math.cos(theta) * orbitRadius;
		double z = Math.sin(theta) * orbitRadius;
		// Organic vertical bobbing + subtle orbital plane wave
		double bob = bobAmp * Math.sin(timeSec * orbitSpeed * 2.2 + index * 1.45)
				+ (bobAmp * 0.44) * Math.cos(theta);
		return new double[]{x, baseHeight + bob, z};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y, pos.z - camera.pos.z);

		int n = count.intValue();
		double r = radius.get();
		double spd = speed.get();
		double bobAmp = bobHeight.get();
		float size = gemSize.floatValue();
		float alpha = opacity.floatValue() / 100f;
		boolean drawAura = showAura.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		double rbSpeed = rainbowSpeed.get();
		int c1 = FxGeometry.resolveColor(useAccent.isEnabled(), firstColor.argb());
		int c2 = secondColor.argb() | 0xFF000000;
		double baseH = p.getBbHeight() * 0.56 + heightOffset.get();
		double timeSec = (System.currentTimeMillis() % 360_000L) / 1000.0;

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			for (int i = 0; i < n; i++) {
				double[] off = gemOffset(i, n, r, timeSec, spd, baseH, bobAmp);
				float gx = (float) off[0];
				float gy = (float) off[1];
				float gz = (float) off[2];

				int primary;
				int secondary;
				if (isRainbow) {
					float hue = (float) ((timeSec * 0.22 * rbSpeed + i / (float) Math.max(1, n)) % 1.0);
					primary = FxGeometry.rainbow(hue);
					secondary = FxGeometry.rainbow(hue + 0.22f);
				} else {
					float gradPhase = (Mth.sin((float) (timeSec * 1.4 + (i * Math.PI * 2.0 / Math.max(1, n)))) + 1f) * 0.5f;
					primary = WorldGeometry.lerpColor(c1, c2, gradPhase);
					secondary = WorldGeometry.lerpColor(c2, c1, gradPhase);
				}
				int highlight = WorldGeometry.lerpColor(primary, 0xFFFFFFFF, 0.42f);

				float selfSpin = (float) (timeSec * (2.6 + spd * 0.9) + i * 0.85);
				float tilt = 0.24f * Mth.sin((float) (timeSec * 1.7 + i * 1.2));

				// Optional outer translucent crystal aura
				if (drawAura) {
					FxGeometry.octahedron(pose, buf, gx, gy, gz,
							size * 1.05f, size * 1.55f, selfSpin, tilt,
							WorldGeometry.withAlpha(highlight, alpha * 0.30f),
							WorldGeometry.withAlpha(primary, alpha * 0.22f),
							WorldGeometry.withAlpha(secondary, alpha * 0.25f));
				}
				// Crisp faceted inner crystal
				FxGeometry.octahedron(pose, buf, gx, gy, gz,
						size * 0.72f, size * 1.18f, selfSpin, tilt,
						WorldGeometry.withAlpha(highlight, alpha),
						WorldGeometry.withAlpha(primary, alpha * 0.9f),
						WorldGeometry.withAlpha(secondary, alpha * 0.85f));
			}
		});
	}
}
