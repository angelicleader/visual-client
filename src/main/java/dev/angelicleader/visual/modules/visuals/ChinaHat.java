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
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 60, 10, 100, 5, "%"));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting first = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final ColorSetting second = add(new ColorSetting("Second Color", 0xFF5AC8FA));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private static final int SEGMENTS = 48;

	public ChinaHat() {
		super("China Hat", "Gradient cone above your head", Category.VISUALS);
		setDescriptionRu("Градиентная «китайская шляпа» над головой");
		setNameRu("Китайская шляпа");
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || camera.isFirstPerson && !firstPerson.isEnabled()) {
			return;
		}
		Vec3 pos = p.getPosition(camera.cameraEntityPartialTicks);
		PoseStack ps = new PoseStack();
		ps.translate(pos.x - camera.pos.x, pos.y - camera.pos.y + p.getBbHeight() + 0.02, pos.z - camera.pos.z);
		float r = radius.floatValue();
		float h = height.floatValue();
		float alpha = opacity.floatValue() / 100f;
		int c1 = useAccent.isEnabled() ? Theme.accent() | 0xFF000000 : first.argb();
		int c2 = second.argb();
		float spin = (System.currentTimeMillis() % 4000L) / 4000f;
		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			float[] apex = {0, h, 0};
			for (int i = 0; i < SEGMENTS; i++) {
				float a0 = (float) (i * Math.PI * 2 / SEGMENTS);
				float a1 = (float) ((i + 1) * Math.PI * 2 / SEGMENTS);
				float[] p0 = {Mth.cos(a0) * r, -0.08f, Mth.sin(a0) * r};
				float[] p1 = {Mth.cos(a1) * r, -0.08f, Mth.sin(a1) * r};
				int e0 = WorldGeometry.withAlpha(gradient(c1, c2, i / (float) SEGMENTS + spin), alpha);
				int e1 = WorldGeometry.withAlpha(gradient(c1, c2, (i + 1) / (float) SEGMENTS + spin), alpha);
				int top = WorldGeometry.withAlpha(c1, alpha * 0.9f);
				WorldGeometry.quad(pose, buf, apex, apex, p1, p0, top, top, e1, e0);
			}
		});
	}

	private static int gradient(int a, int b, float t) {
		float f = (Mth.sin(t * (float) Math.PI * 2) + 1) / 2f;
		return WorldGeometry.lerpColor(a, b, f);
	}
}
