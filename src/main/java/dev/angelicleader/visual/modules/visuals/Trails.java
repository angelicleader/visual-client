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
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** A fading ribbon that follows your own player. */
public class Trails extends Module {
	public final NumberSetting length = add(new NumberSetting("Length", 20, 5, 60, 1));
	public final NumberSetting height = add(new NumberSetting("Height", 1.0, 0.1, 2.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 55, 10, 100, 5, "%"));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", true));

	private final Deque<Vec3> points = new ArrayDeque<>();

	public Trails() {
		super("Trails", "Fading ribbon behind you", Category.VISUALS);
		setDescriptionRu("Плавно исчезающий след за игроком");
		setNameRu("Следы");
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			points.clear();
			return;
		}
		Vec3 now = p.position();
		Vec3 last = points.peekFirst();
		if (last == null || last.distanceToSqr(now) > 1.0E-4) {
			points.addFirst(now);
		} else if (!points.isEmpty()) {
			// standing still: let the trail shrink
			points.pollLast();
		}
		while (points.size() > length.intValue()) {
			points.pollLast();
		}
	}

	@Override
	protected void onDisable() {
		points.clear();
	}

	public int pointCount() {
		return points.size();
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || points.size() < 2 || camera.isFirstPerson && !firstPerson.isEnabled()) {
			return;
		}
		List<Vec3> pts = new ArrayList<>(points.size() + 1);
		pts.add(p.getPosition(camera.cameraEntityPartialTicks));
		pts.addAll(points);
		Vec3 cam = camera.pos;
		float h = height.floatValue();
		float alpha = opacity.floatValue() / 100f;
		int base = useAccent.isEnabled() ? Theme.accent() | 0xFF000000 : color.argb();
		int n = pts.size();
		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (int i = 0; i < n - 1; i++) {
				Vec3 a = pts.get(i);
				Vec3 b = pts.get(i + 1);
				float fa = 1f - i / (float) (n - 1);
				float fb = 1f - (i + 1) / (float) (n - 1);
				float ax = (float) (a.x - cam.x), ay = (float) (a.y - cam.y), az = (float) (a.z - cam.z);
				float bx = (float) (b.x - cam.x), by = (float) (b.y - cam.y), bz = (float) (b.z - cam.z);
				int ca = WorldGeometry.withAlpha(base, alpha * fa);
				int cb = WorldGeometry.withAlpha(base, alpha * fb);
				int ta = WorldGeometry.withAlpha(base, alpha * fa * 0.15f);
				int tb = WorldGeometry.withAlpha(base, alpha * fb * 0.15f);
				WorldGeometry.quad(pose, buf, new float[]{ax, ay, az}, new float[]{bx, by, bz}, new float[]{bx, by + h, bz}, new float[]{ax, ay + h, az},
						ca, cb, tb, ta);
			}
		});
	}
}
