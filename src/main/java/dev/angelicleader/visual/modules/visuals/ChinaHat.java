package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.gui.Theme;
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

/** A translucent gradient cone ("China hat") above your head, drawn in world space with the game's own pipeline. */
public class ChinaHat extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.65, 0.3, 1.2, 0.05));
	public final NumberSetting height = add(new NumberSetting("Height", 0.3, 0.1, 0.8, 0.05));
	public final NumberSetting yOffset = add(new NumberSetting("Height Offset", 0.02, -0.20, 0.50, 0.02));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.0, 0.0, 4.0, 0.1));
	public final NumberSetting segments = add(new NumberSetting("Smoothness", 48, 8, 96, 4));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 60, 10, 100, 5, "%"));
	public final BoolSetting brimOutline = add(new BoolSetting("Brim Glow", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting first = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting second = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting hideSneaking = add(new BoolSetting("Hide Sneaking", false));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	public ChinaHat() {
		super("China Hat", "Gradient cone above your head", Category.VISUALS);
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible()
				|| (camera.isFirstPerson && !firstPerson.isEnabled())
				|| (hideSneaking.isEnabled() && p.isCrouching())) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y + p.getBbHeight() + yOffset.get(), pos.z - camera.pos.z);
		float r = radius.floatValue();
		float h = height.floatValue();
		int segs = Math.max(8, segments.intValue());
		float alpha = opacity.floatValue() / 100f;
		boolean showBrim = brimOutline.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		double timeSec = System.currentTimeMillis() / 1000.0;
		float spin = (float) ((timeSec * 0.25 * spinSpeed.get()) % 1.0);
		float rbPhase = (float) ((timeSec * 0.22 * rainbowSpeed.get()) % 1.0);
		int c1 = isRainbow ? FxGeometry.rainbow(rbPhase) : (useAccent.isEnabled() ? Theme.accent() | 0xFF000000 : first.argb());
		int c2 = isRainbow ? FxGeometry.rainbow(rbPhase + 0.35f) : second.argb();
		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			float[] apex = {0, h, 0};
			for (int i = 0; i < segs; i++) {
				float t0 = i / (float) segs;
				float t1 = (i + 1) / (float) segs;
				float a0 = (float) (t0 * Math.PI * 2);
				float a1 = (float) (t1 * Math.PI * 2);
				float[] p0 = {Mth.cos(a0) * r, -0.08f, Mth.sin(a0) * r};
				float[] p1 = {Mth.cos(a1) * r, -0.08f, Mth.sin(a1) * r};
				int col0 = isRainbow ? FxGeometry.rainbow(t0 + rbPhase) : gradient(c1, c2, t0 + spin);
				int col1 = isRainbow ? FxGeometry.rainbow(t1 + rbPhase) : gradient(c1, c2, t1 + spin);
				int e0 = WorldGeometry.withAlpha(col0, alpha);
				int e1 = WorldGeometry.withAlpha(col1, alpha);
				int top = WorldGeometry.withAlpha(c1, alpha * 0.9f);
				WorldGeometry.quad(pose, buf, apex, apex, p1, p0, top, top, e1, e0);
			}
			if (showBrim) {
				Visual3dGeo.horizontalGlowRing(pose, buf, 0f, -0.08f, 0f, r, 0.014f, 0.036f, segs, c1, c2, spin, Math.min(1f, alpha * 1.15f));
			}
		});
	}

	private static int gradient(int a, int b, float t) {
		float f = (Mth.sin(t * (float) Math.PI * 2) + 1) / 2f;
		return WorldGeometry.lerpColor(a, b, f);
	}
}
