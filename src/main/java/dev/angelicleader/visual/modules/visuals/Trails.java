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
	public final NumberSetting yOffset = add(new NumberSetting("Y Offset", 0.0, 0.0, 1.5, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 55, 10, 100, 5, "%"));
	public final NumberSetting topOpacity = add(new NumberSetting("Top Fade", 15, 0, 100, 5, "%"));
	public final BoolSetting edgeGlow = add(new BoolSetting("Bottom Glow Line", false));
	public final BoolSetting onlySprinting = add(new BoolSetting("Only Sprinting", false));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final BoolSetting gradient = add(new BoolSetting("Two-Tone Gradient", false).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled() && gradient.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", true));

	private final Deque<Vec3> points = new ArrayDeque<>();

	public Trails() {
		super("Trails", "Fading ribbon behind you", Category.VISUALS);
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
		boolean allowRecord = !onlySprinting.isEnabled() || p.isSprinting();
		if (allowRecord && (last == null || last.distanceToSqr(now) > 1.0E-4)) {
			points.addFirst(now);
		} else if (!points.isEmpty()) {
			// standing still or sprint-filtered: let the trail shrink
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
		float yOff = yOffset.floatValue();
		float alpha = opacity.floatValue() / 100f;
		float topMul = topOpacity.floatValue() / 100f;
		boolean glowLine = edgeGlow.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		boolean useGrad = gradient.isEnabled();
		float rbPhase = (float) (((System.currentTimeMillis() / 1000.0) * 0.25 * rainbowSpeed.get()) % 1.0);
		int base1 = useAccent.isEnabled() ? Theme.accent() | 0xFF000000 : (color.argb() | 0xFF000000);
		int base2 = secondColor.argb() | 0xFF000000;
		int n = pts.size();
		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (int i = 0; i < n - 1; i++) {
				Vec3 a = pts.get(i);
				Vec3 b = pts.get(i + 1);
				float t0 = i / (float) (n - 1);
				float t1 = (i + 1) / (float) (n - 1);
				float fa = 1f - t0;
				float fb = 1f - t1;
				float ax = (float) (a.x - cam.x), ay = (float) (a.y - cam.y + yOff), az = (float) (a.z - cam.z);
				float bx = (float) (b.x - cam.x), by = (float) (b.y - cam.y + yOff), bz = (float) (b.z - cam.z);
				int colA = isRainbow ? FxGeometry.rainbow(t0 * 0.75f + rbPhase)
						: (useGrad ? WorldGeometry.lerpColor(base1, base2, t0) : base1);
				int colB = isRainbow ? FxGeometry.rainbow(t1 * 0.75f + rbPhase)
						: (useGrad ? WorldGeometry.lerpColor(base1, base2, t1) : base1);
				int ca = WorldGeometry.withAlpha(colA, alpha * fa);
				int cb = WorldGeometry.withAlpha(colB, alpha * fb);
				int ta = WorldGeometry.withAlpha(colA, alpha * fa * topMul);
				int tb = WorldGeometry.withAlpha(colB, alpha * fb * topMul);
				WorldGeometry.quad(pose, buf, new float[]{ax, ay, az}, new float[]{bx, by, bz}, new float[]{bx, by + h, bz}, new float[]{ax, ay + h, az},
						ca, cb, tb, ta);
				if (glowLine) {
					FxGeometry.beam(pose, buf, ax, ay + 0.01f, az, bx, by + 0.01f, bz, 0.02f,
							WorldGeometry.withAlpha(Visual3dGeo.brighten(colA, 0.35f), Math.min(1f, alpha * 1.25f) * fa),
							WorldGeometry.withAlpha(Visual3dGeo.brighten(colB, 0.35f), Math.min(1f, alpha * 1.25f) * fb));
				}
			}
		});
	}
}
