package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

/**
 * Stylized 2D screen overlays rendered via {@link Render2D} (Vulkan + OpenGL safe):
 * low-health heartbeat vignette, sprint/flight speed lines, tinted vignette, and cinematic bars.
 */
public class ScreenEffects extends Module {
	private static final int CRIMSON = 0xFFC81428;

	public final BoolSetting lowHealth = add(new BoolSetting("Low Health Vignette", true));
	public final NumberSetting healthThreshold = add(new NumberSetting("Health Threshold", 8, 2, 16, 1, " HP").visibleWhen(lowHealth::isEnabled));
	public final NumberSetting pulseSpeed = add(new NumberSetting("Pulse Speed", 1.0, 0.3, 2.5, 0.1, "x").visibleWhen(lowHealth::isEnabled));
	public final ColorSetting lowHealthColor = add(new ColorSetting("Low Health Color", CRIMSON).visibleWhen(lowHealth::isEnabled));
	public final BoolSetting speedLines = add(new BoolSetting("Sprint Speed Lines", true));
	public final NumberSetting speedLineOpacity = add(new NumberSetting("Speed Line Opacity", 40, 10, 100, 5, "%").visibleWhen(speedLines::isEnabled));
	public final NumberSetting speedLineCount = add(new NumberSetting("Speed Line Count", 24, 8, 48, 2).visibleWhen(speedLines::isEnabled));
	public final NumberSetting speedLineLength = add(new NumberSetting("Speed Line Length", 100, 40, 200, 10, "%").visibleWhen(speedLines::isEnabled));
	public final ColorSetting speedLineColor = add(new ColorSetting("Speed Line Color", 0xFFFFFFFF).visibleWhen(speedLines::isEnabled));
	public final BoolSetting speedLinesFlight = add(new BoolSetting("Speed Lines in Flight", true).visibleWhen(speedLines::isEnabled));
	public final BoolSetting darkVignette = add(new BoolSetting("Dark Vignette", false));
	public final NumberSetting vignetteStrength = add(new NumberSetting("Vignette Strength", 45, 10, 90, 5, "%").visibleWhen(darkVignette::isEnabled));
	public final NumberSetting vignetteDepth = add(new NumberSetting("Vignette Depth", 20, 8, 40, 2, "%").visibleWhen(darkVignette::isEnabled));
	public final ColorSetting vignetteColor = add(new ColorSetting("Vignette Color", 0xFF000000).visibleWhen(darkVignette::isEnabled));
	public final BoolSetting cinematicBars = add(new BoolSetting("Cinematic Bars", false));
	public final NumberSetting barHeight = add(new NumberSetting("Bar Height", 10, 4, 22, 1, "%").visibleWhen(cinematicBars::isEnabled));
	public final NumberSetting barOpacity = add(new NumberSetting("Bar Opacity", 100, 20, 100, 5, "%").visibleWhen(cinematicBars::isEnabled));
	public final ColorSetting barColor = add(new ColorSetting("Bar Color", 0xFF000000).visibleWhen(cinematicBars::isEnabled));

	private long lastNanos;
	private float lowHealthAnim;
	private float sprintAnim;
	private float cinematicAnim;

	public ScreenEffects() {
		super("Screen FX", "Low health heartbeat vignette, sprint speed lines, and cinematic overlays", Category.VISUALS);
	}

	/** Draws all enabled 2D screen overlays in GUI coordinates. */
	public void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc == null ? null : mc.player;
		if (player == null) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		if (w <= 0 || h <= 0) {
			return;
		}

		long now = System.nanoTime();
		float dt = lastNanos == 0L ? 0.016f : (float) Math.min(0.1, (now - lastNanos) / 1_000_000_000.0);
		lastNanos = now;
		double timeSec = now / 1_000_000_000.0;

		if (darkVignette.isEnabled()) {
			float strength = vignetteStrength.floatValue() / 100.0f;
			float depth = vignetteDepth.floatValue() / 100.0f;
			drawEdgeVignette(g, w, h, vignetteColor.argb(), strength * 0.72f, depth);
		}

		float targetLowHealth = lowHealth.isEnabled() && player.isAlive() && player.getHealth() > 0f
				? lowHealthSeverity(player.getHealth(), healthThreshold.floatValue())
				: 0f;
		lowHealthAnim = approach(lowHealthAnim, targetLowHealth, dt, 7.0f);
		if (lowHealthAnim > 0.01f) {
			float pulse = heartbeatPulse(timeSec, lowHealthAnim, pulseSpeed.get());
			float alpha = Math.min(0.78f, lowHealthAnim * (0.34f + 0.42f * pulse));
			float depth = 0.16f + 0.09f * pulse;
			drawEdgeVignette(g, w, h, lowHealthColor.argb(), alpha, depth);
		}

		boolean fastMove = player.isSprinting() || (speedLinesFlight.isEnabled() && player.isFallFlying());
		float targetSprint = speedLines.isEnabled() && fastMove ? 1.0f : 0.0f;
		sprintAnim = approach(sprintAnim, targetSprint, dt, 9.0f);
		if (sprintAnim > 0.01f) {
			drawSpeedLines(g, w, h, sprintAnim * (speedLineOpacity.floatValue() / 100.0f),
					speedLineCount.intValue(), speedLineLength.floatValue() / 100.0f, speedLineColor.argb(), timeSec);
		}

		float targetBars = cinematicBars.isEnabled() ? 1.0f : 0.0f;
		cinematicAnim = approach(cinematicAnim, targetBars, dt, 8.0f);
		if (cinematicAnim > 0.01f) {
			float barH = h * (barHeight.floatValue() / 100.0f) * cinematicAnim;
			int barCol = ColorUtil.withAlpha(barColor.argb(), Math.round((barOpacity.floatValue() / 100.0f) * 255f));
			Render2D.rect(g, 0, 0, w, barH, 0, barCol);
			Render2D.rect(g, 0, h - barH, w, barH, 0, barCol);
		}
	}

	private static void drawEdgeVignette(GuiGraphicsExtractor g, int w, int h, int rgb, float alpha, float depthFrac) {
		int edge = ColorUtil.withAlpha(rgb, Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f));
		int clear = ColorUtil.withAlpha(rgb, 0);
		float bx = Math.max(12f, w * depthFrac);
		float by = Math.max(12f, h * depthFrac);

		// Top, bottom, left, right smooth gradient bands
		Render2D.gradient(g, 0, 0, w, by, 0, edge, edge, clear, clear);
		Render2D.gradient(g, 0, h - by, w, by, 0, clear, clear, edge, edge);
		Render2D.gradient(g, 0, 0, bx, h, 0, edge, clear, clear, edge);
		Render2D.gradient(g, w - bx, 0, bx, h, 0, clear, edge, edge, clear);

		// Subtle corner reinforcement for a natural rounded vignette silhouette
		int corner = ColorUtil.withAlpha(rgb, Math.round(Math.max(0f, Math.min(1f, alpha * 0.45f)) * 255f));
		float cw = bx * 1.15f;
		float ch = by * 1.15f;
		Render2D.gradient(g, 0, 0, cw, ch, 0, corner, clear, clear, clear);
		Render2D.gradient(g, w - cw, 0, cw, ch, 0, clear, corner, clear, clear);
		Render2D.gradient(g, w - cw, h - ch, cw, ch, 0, clear, clear, corner, clear);
		Render2D.gradient(g, 0, h - ch, cw, ch, 0, clear, clear, clear, corner);
	}

	private static void drawSpeedLines(GuiGraphicsExtractor g, int w, int h, float opacity,
			int lineCount, float lenScale, int lineRgb, double timeSec) {
		float cx = w / 2.0f;
		float cy = h / 2.0f;
		float diag = (float) Math.hypot(cx, cy);
		float innerRadius = diag * 0.64f;
		int count = Math.max(4, lineCount);

		for (int i = 0; i < count; i++) {
			float seed = (float) ((i * 0.61803398875) % 1.0);
			float angle = (float) ((i / (double) count) * Math.PI * 2.0 + (seed - 0.5) * 0.14);
			double phase = (timeSec * (2.6 + seed * 1.8) + i * 0.37) % 1.0;
			float shimmer = (float) (0.45 + 0.55 * Math.sin(phase * Math.PI));
			float radialOffset = (float) (phase * diag * 0.12);

			float startR = innerRadius + radialOffset;
			float len = diag * (0.20f + 0.14f * seed) * lenScale;
			float thickness = 1.1f + 0.7f * seed;

			int outerCol = ColorUtil.withAlpha(lineRgb, Math.round(Math.max(0f, Math.min(1f, opacity * shimmer)) * 255f));
			int innerCol = ColorUtil.withAlpha(lineRgb, 0);

			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(angle);
			Render2D.horizontalGradient(g, startR, -thickness / 2.0f, len, thickness, thickness / 2.0f, innerCol, outerCol);
			g.pose().popMatrix();
		}
	}

	/** Pure helper: 0 when above threshold; scales smoothly from 0.35 to 1.0 as health drops toward 0. */
	public static float lowHealthSeverity(float health, float threshold) {
		if (threshold <= 0f || health > threshold || health <= 0f) {
			return 0f;
		}
		float deficit = Math.max(0f, Math.min(1f, (threshold - health) / threshold));
		return 0.35f + 0.65f * deficit;
	}

	/** Pure helper: double-peak heartbeat curve in [0, 1] whose rate increases with severity. */
	public static float heartbeatPulse(double timeSec, float severity) {
		return heartbeatPulse(timeSec, severity, 1.0);
	}

	/** Pure helper: double-peak heartbeat curve in [0, 1] with configurable speed multiplier. */
	public static float heartbeatPulse(double timeSec, float severity, double speedMultiplier) {
		double rate = (1.1 + Math.max(0f, Math.min(1f, severity)) * 0.7) * Math.max(0.1, speedMultiplier);
		double cycle = (timeSec * rate) % 1.0;
		if (cycle < 0) {
			cycle += 1.0;
		}
		double beat1 = Math.exp(-Math.pow((cycle - 0.16) / 0.06, 2.0));
		double beat2 = 0.72 * Math.exp(-Math.pow((cycle - 0.34) / 0.055, 2.0));
		return (float) Math.max(0.0, Math.min(1.0, Math.max(beat1, beat2)));
	}

	private static float approach(float current, float target, float dt, float speed) {
		float f = 1.0f - (float) Math.exp(-Math.max(0f, dt) * speed);
		return current + (target - current) * f;
	}

	@Override
	protected void onDisable() {
		lastNanos = 0L;
		lowHealthAnim = 0f;
		sprintAnim = 0f;
		cinematicAnim = 0f;
	}
}
