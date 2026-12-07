package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Long persistent glowing 3D path line with spinning diamond route nodes along your travel route.
 * Unlike short fading Trails, Breadcrumbs stays visible when standing still and auto-clears on
 * dimension change, teleport, or disable.
 */
public class Breadcrumbs extends Module {
	public final NumberSetting maxDistance = add(new NumberSetting("Max Distance", 120, 20, 400, 10, "m"));
	public final NumberSetting maxPoints = add(new NumberSetting("Max Points", 300, 50, 1000, 25));
	public final NumberSetting stepSpacing = add(new NumberSetting("Step Spacing", 0.45, 0.15, 2.0, 0.05, "m"));
	public final NumberSetting verticalOffset = add(new NumberSetting("Vertical Offset", 0.15, 0.0, 1.5, 0.05));
	public final NumberSetting lineWidth = add(new NumberSetting("Width", 0.035, 0.015, 0.1, 0.005));
	public final BoolSetting glowLayer = add(new BoolSetting("Outer Glow", true));
	public final BoolSetting showNodes = add(new BoolSetting("Diamond Nodes", true));
	public final NumberSetting nodeSpacing = add(new NumberSetting("Node Spacing", 1.6, 0.4, 6.0, 0.2, "m").visibleWhen(() -> showNodes.isEnabled()));
	public final NumberSetting nodeScale = add(new NumberSetting("Node Size", 1.0, 0.5, 2.5, 0.1).visibleWhen(() -> showNodes.isEnabled()));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 75, 10, 100, 5, "%"));
	public final ModeSetting colorMode = add(new ModeSetting("Color Mode", "Accent", "Accent", "Gradient", "Rainbow", "Custom"));
	public final NumberSetting colorSpeed = add(new NumberSetting("Color Speed", 1.0, 0.0, 4.0, 0.1).visibleWhen(() -> !colorMode.is("Custom")));
	public final ColorSetting firstColor = add(new ColorSetting("First Color", 0xFFB48CFF)
			.visibleWhen(() -> colorMode.is("Gradient") || colorMode.is("Custom")));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA)
			.visibleWhen(() -> colorMode.is("Gradient")));

	private static final double TELEPORT_RESET_DIST_SQ = 64.0 * 64.0;

	private final Deque<Vec3> path = new ArrayDeque<>();
	private String lastDimension;

	public Breadcrumbs() {
		super("Breadcrumbs", "Persistent glowing 3D path and diamond route nodes", Category.VISUALS);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null) {
			clearPath();
			lastDimension = null;
			return;
		}
		String dim = level.dimension().identifier().toString();
		if (lastDimension != null && !lastDimension.equals(dim)) {
			clearPath();
		}
		lastDimension = dim;

		Vec3 now = player.position();
		Vec3 newest = path.peekLast();
		if (newest != null && newest.distanceToSqr(now) > TELEPORT_RESET_DIST_SQ) {
			clearPath();
		}
		appendAndPrune(path, now, stepSpacing.get(), maxDistance.get(), maxPoints.intValue());
	}

	@Override
	protected void onDisable() {
		clearPath();
		lastDimension = null;
	}

	public void clearPath() {
		path.clear();
	}

	public int pointCount() {
		return path.size();
	}

	/**
	 * Pure-Java path append and distance/count pruning logic.
	 * Points are stored oldest-first ({@code peekFirst}) to newest-last ({@code peekLast}).
	 */
	public static boolean appendAndPrune(Deque<Vec3> points, Vec3 nextPoint, double minSpacing, double maxDist, int maxCount) {
		double minDistSq = minSpacing * minSpacing;
		Vec3 last = points.peekLast();
		boolean added = false;
		if (last == null || last.distanceToSqr(nextPoint) >= minDistSq) {
			points.addLast(nextPoint);
			added = true;
		}
		while (points.size() > Math.max(2, maxCount)) {
			points.pollFirst();
		}
		if (maxDist > 0 && points.size() >= 2) {
			double total = totalPathLength(points);
			while (total > maxDist && points.size() > 2) {
				Vec3 removed = points.pollFirst();
				Vec3 next = points.peekFirst();
				if (removed != null && next != null) {
					total -= removed.distanceTo(next);
				}
			}
		}
		return added;
	}

	/** Pure-Java polyline length across an ordered sequence of points. */
	public static double totalPathLength(Iterable<Vec3> points) {
		double total = 0.0;
		Vec3 prev = null;
		for (Vec3 p : points) {
			if (prev != null) {
				total += prev.distanceTo(p);
			}
			prev = p;
		}
		return total;
	}

	/** Resolves breadcrumb color along normalized path coordinate {@code t} in [0, 1]. */
	public static int sampleColor(String mode, int accentArgb, int firstArgb, int secondArgb, float t, float timePhase) {
		if ("Rainbow".equalsIgnoreCase(mode)) {
			return FxGeometry.rainbow(t * 0.85f - timePhase);
		}
		if ("Gradient".equalsIgnoreCase(mode)) {
			float f = (Mth.sin((t + timePhase) * (float) Math.PI * 2f) + 1f) * 0.5f;
			return WorldGeometry.lerpColor(firstArgb | 0xFF000000, secondArgb | 0xFF000000, f);
		}
		if ("Custom".equalsIgnoreCase(mode)) {
			return firstArgb | 0xFF000000;
		}
		// Accent mode: smooth subtle shimmer between accent and soft lighter tint
		int lightAccent = WorldGeometry.lerpColor(accentArgb | 0xFF000000, 0xFFFFFFFF, 0.28f);
		float wave = (Mth.sin((t * 2f - timePhase * 2f) * (float) Math.PI) + 1f) * 0.5f;
		return WorldGeometry.lerpColor(accentArgb | 0xFF000000, lightAccent, wave * 0.5f);
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || path.isEmpty()) {
			return;
		}
		List<Vec3> pts = new ArrayList<>(path.size() + 1);
		pts.addAll(path);
		Vec3 live = player.getPosition(camera.cameraEntityPartialTicks);
		if (pts.getLast().distanceToSqr(live) > 1.0E-5) {
			pts.add(live);
		}
		int n = pts.size();
		if (n < 2) {
			return;
		}

		Vec3 cam = camera.pos;
		float yOff = verticalOffset.floatValue();
		float halfW = lineWidth.floatValue() * 0.5f;
		float alpha = opacity.floatValue() / 100f;
		boolean glow = glowLayer.isEnabled();
		boolean nodes = showNodes.isEnabled();
		float nScale = nodeScale.floatValue();
		String mode = colorMode.get();
		int accent = FxGeometry.resolveColor(true, firstColor.argb());
		int c1 = firstColor.argb();
		int c2 = secondColor.argb();
		float timePhase = (float) (((System.currentTimeMillis() / 6000.0) * colorSpeed.get()) % 1.0);
		float spinRad = (System.currentTimeMillis() % 3200L) / 3200f * (float) (Math.PI * 2.0);
		int nodeStep = Math.max(1, Math.round(nodeSpacing.floatValue() / Math.max(0.15f, stepSpacing.floatValue())));

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (int i = 0; i < n - 1; i++) {
				Vec3 a = pts.get(i);
				Vec3 b = pts.get(i + 1);
				float ta = i / (float) (n - 1);
				float tb = (i + 1) / (float) (n - 1);
				// Gentle fade at the oldest 15% of the breadcrumb trail
				float fadeA = ta < 0.15f ? ta / 0.15f : 1f;
				float fadeB = tb < 0.15f ? tb / 0.15f : 1f;

				int baseA = sampleColor(mode, accent, c1, c2, ta, timePhase);
				int baseB = sampleColor(mode, accent, c1, c2, tb, timePhase);

				float ax = (float) (a.x - cam.x);
				float ay = (float) (a.y - cam.y + yOff);
				float az = (float) (a.z - cam.z);
				float bx = (float) (b.x - cam.x);
				float by = (float) (b.y - cam.y + yOff);
				float bz = (float) (b.z - cam.z);

				// Outer soft glow beam
				if (glow) {
					FxGeometry.beam(pose, buf, ax, ay, az, bx, by, bz, halfW * 1.9f,
							WorldGeometry.withAlpha(baseA, alpha * 0.30f * fadeA),
							WorldGeometry.withAlpha(baseB, alpha * 0.30f * fadeB));
				}
				// Crisp bright inner beam
				FxGeometry.beam(pose, buf, ax, ay, az, bx, by, bz, halfW,
						WorldGeometry.withAlpha(baseA, alpha * fadeA),
						WorldGeometry.withAlpha(baseB, alpha * fadeB));

				if (nodes && i > 0 && i % nodeStep == 0) {
					float nodeSize = Math.max(0.055f, halfW * 2.4f) * nScale;
					int topCol = WorldGeometry.withAlpha(WorldGeometry.lerpColor(baseA, 0xFFFFFFFF, 0.35f), alpha * fadeA);
					int botCol = WorldGeometry.withAlpha(baseA, alpha * 0.75f * fadeA);
					FxGeometry.diamond(pose, buf, ax, ay + 0.04f, az, nodeSize, spinRad + i * 0.55f, topCol, botCol);
				}
			}
		});
	}
}
