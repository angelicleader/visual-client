package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Iconic expanding glowing gradient rings spawned under the player's feet on each jump. */
public class JumpCircles extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 1.2, 0.5, 3.0, 0.1));
	public final NumberSetting duration = add(new NumberSetting("Duration", 1.0, 0.3, 3.0, 0.1, "s"));
	public final NumberSetting ringWidth = add(new NumberSetting("Ring Width", 0.18, 0.05, 0.5, 0.02));
	public final NumberSetting glowSize = add(new NumberSetting("Glow Size", 1.45, 0.0, 3.0, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final ModeSetting fadeCurve = add(new ModeSetting("Fade Curve", "Smooth", "Smooth", "Linear", "Sharp"));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting first = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting second = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.0, 0.0, 4.0, 0.1));
	public final BoolSetting innerEcho = add(new BoolSetting("Inner Echo", true));
	public final BoolSetting filledCenter = add(new BoolSetting("Filled Center", false));

	private static final int SEGMENTS = 56;
	private static final int MAX_CIRCLES = 24;
	private static final float TWO_PI = (float) (Math.PI * 2.0);

	private record Circle(double x, double y, double z, long createdMs) {
	}

	private final Deque<Circle> circles = new ArrayDeque<>();
	private boolean wasOnGround;
	private int lastPlayerId = Integer.MIN_VALUE;

	public JumpCircles() {
		super("Jump Circles", "Expanding glowing gradient rings when you jump", Category.VISUALS);
	}

	/** Pure-Java jump trigger check: transitioning from grounded to upward airborne motion. */
	public static boolean shouldSpawnJump(boolean wasOnGround, boolean onGround, double deltaY) {
		return wasOnGround && !onGround && deltaY > 0.05;
	}

	/** Normalized lifetime progress in {@code [0, 1]} (or {@code > 1} once expired). */
	public static float progress(long ageMs, long durationMs) {
		if (durationMs <= 0L) {
			return 1f;
		}
		return Math.max(0f, ageMs / (float) durationMs);
	}

	/** Smoothly eased ring radius from initial burst to {@code maxRadius}. */
	public static float expandedRadius(float maxRadius, float progress) {
		float eased = (float) Easing.OUT_CUBIC.apply(progress);
		return maxRadius * (0.16f + 0.84f * eased);
	}

	/** Smooth fade-in then fade-out alpha using the selected curve ("Smooth", "Linear", or "Sharp"). */
	public static float fadeAlpha(float baseAlpha, float progress, String curve) {
		if (progress <= 0f || progress >= 1f) {
			return 0f;
		}
		float fadeIn = Math.min(1f, progress / 0.08f);
		float t = Math.max(0f, (progress - 0.08f) / 0.92f);
		float rem = 1f - t;
		float fadeOut;
		if ("Linear".equalsIgnoreCase(curve)) {
			fadeOut = rem;
		} else if ("Sharp".equalsIgnoreCase(curve)) {
			fadeOut = rem * rem * rem;
		} else {
			fadeOut = rem * rem;
		}
		return Math.max(0f, Math.min(1f, baseAlpha * fadeIn * fadeOut));
	}

	/** Smooth fade-in then cubic fade-out alpha for a jump circle. */
	public static float fadeAlpha(float baseAlpha, float progress) {
		return fadeAlpha(baseAlpha, progress, "Smooth");
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			circles.clear();
			wasOnGround = false;
			lastPlayerId = Integer.MIN_VALUE;
			return;
		}
		if (p.getId() != lastPlayerId) {
			lastPlayerId = p.getId();
			wasOnGround = p.onGround();
			circles.clear();
			return;
		}
		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		if (shouldSpawnJump(wasOnGround, p.onGround(), p.getDeltaMovement().y)) {
			circles.addLast(new Circle(p.getX(), p.getY() + 0.018, p.getZ(), now));
			while (circles.size() > MAX_CIRCLES) {
				circles.pollFirst();
			}
		}
		wasOnGround = p.onGround();

		Iterator<Circle> it = circles.iterator();
		while (it.hasNext()) {
			if (now - it.next().createdMs > durMs) {
				it.remove();
			}
		}
	}

	@Override
	protected void onDisable() {
		circles.clear();
		wasOnGround = false;
		lastPlayerId = Integer.MIN_VALUE;
	}

	public int activeCircleCount() {
		return circles.size();
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (circles.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		float maxR = radius.floatValue();
		float halfW = ringWidth.floatValue() * 0.5f;
		float glowMul = glowSize.floatValue();
		float baseAlpha = opacity.floatValue() / 100f;
		float spin = spinSpeed.floatValue();
		String curve = fadeCurve.get();
		boolean showEcho = innerEcho.isEnabled();
		boolean showFill = filledCenter.isEnabled();
		int c1;
		int c2;
		if (rainbow.isEnabled()) {
			float hue = (float) (((now / 1000.0) * 0.22 * rainbowSpeed.get()) % 1.0);
			c1 = FxGeometry.rainbow(hue);
			c2 = FxGeometry.rainbow(hue + 0.28f);
		} else {
			c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), first.argb());
			c2 = second.argb() | 0xFF000000;
		}
		Vec3 cam = camera.pos;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Circle circle : circles) {
				float p = progress(now - circle.createdMs, durMs);
				if (p >= 1f) {
					continue;
				}
				float a = fadeAlpha(baseAlpha, p, curve);
				if (a <= 0.004f) {
					continue;
				}
				float r = expandedRadius(maxR, p);
				float widthNow = halfW * (0.65f + 0.35f * (1f - p));
				float glow = widthNow * glowMul;
				float phase = (now - circle.createdMs) * 0.0005f * spin;
				float cx = (float) (circle.x - cam.x);
				float cy = (float) (circle.y - cam.y);
				float cz = (float) (circle.z - cam.z);

				// Optional translucent radial center pulse
				if (showFill && r > 0.02f) {
					int centerCol = WorldGeometry.withAlpha(c1, a * 0.26f);
					int edgeCol = WorldGeometry.withAlpha(c2, 0f);
					for (int i = 0; i < SEGMENTS; i++) {
						float a0 = (i / (float) SEGMENTS) * TWO_PI;
						float a1 = ((i + 1) / (float) SEGMENTS) * TWO_PI;
						Visual3dGeo.tri(pose, buf,
								cx, cy - 0.002f, cz, centerCol,
								cx + Mth.cos(a0) * r, cy - 0.002f, cz + Mth.sin(a0) * r, edgeCol,
								cx + Mth.cos(a1) * r, cy - 0.002f, cz + Mth.sin(a1) * r, edgeCol);
					}
				}

				// Primary glowing gradient ring
				Visual3dGeo.horizontalGlowRing(pose, buf, cx, cy, cz, r, widthNow, glow, SEGMENTS, c1, c2, phase, a);
				// Optional counter-spinning inner echo ring
				if (showEcho && r > widthNow * 3f) {
					Visual3dGeo.horizontalGlowRing(pose, buf, cx, cy + 0.004f, cz, r * 0.66f,
							widthNow * 0.45f, glow * 0.65f, 40, c2, c1, -phase * 1.35f, a * 0.42f);
				}
			}
		});
	}
}
