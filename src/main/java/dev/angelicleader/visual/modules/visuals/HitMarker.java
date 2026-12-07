package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Crisp animated crosshair hitmarker flash on entity attack with crit styling and optional custom client hit sound. */
public class HitMarker extends Module {
	public final ModeSetting shape = add(new ModeSetting("Shape", "X", "X", "Cross", "Diamond", "Circle"));
	public final ModeSetting sound = add(new ModeSetting("Sound", "None", "None", "Bell", "Amethyst", "Note Pling", "Orb"));
	public final NumberSetting pitch = add(new NumberSetting("Pitch", 1.2, 0.5, 2.0, 0.05).visibleWhen(() -> !sound.is("None")));
	public final NumberSetting volume = add(new NumberSetting("Volume", 60, 5, 100, 5, "%").visibleWhen(() -> !sound.is("None")));
	public final NumberSetting size = add(new NumberSetting("Size", 7.0, 3.0, 16.0, 0.5));
	public final NumberSetting gap = add(new NumberSetting("Gap", 3.0, 1.0, 8.0, 0.5));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 1.5, 0.8, 3.5, 0.1));
	public final NumberSetting expandAmount = add(new NumberSetting("Kick Expand", 2.5, 0.0, 8.0, 0.5));
	public final NumberSetting duration = add(new NumberSetting("Duration", 220, 80, 600, 10, "ms"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 100, 20, 100, 5, "%"));
	public final BoolSetting outline = add(new BoolSetting("Outline", true));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", false));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFFFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final BoolSetting critHighlight = add(new BoolSetting("Crit Style", true));
	public final ColorSetting critColor = add(new ColorSetting("Crit Color", 0xFFFF5555).visibleWhen(critHighlight::isEnabled));
	public final NumberSetting critScale = add(new NumberSetting("Crit Scale", 1.25, 1.0, 2.0, 0.05, "x").visibleWhen(critHighlight::isEnabled));
	public final NumberSetting critPitch = add(new NumberSetting("Crit Pitch", 1.5, 0.5, 2.0, 0.05)
			.visibleWhen(() -> critHighlight.isEnabled() && !sound.is("None")));
	public final BoolSetting playersOnly = add(new BoolSetting("Players Only", false));

	private long lastHitMs = -1L;
	private boolean lastHitCrit;

	public HitMarker() {
		super("Hitmarker", "Animated crosshair X flash and optional sound when attacking an entity", Category.VISUALS);
	}

	/** Invoked from Fabric's {@code AttackEntityCallback} on client-side attacks. */
	public void onAttack(Entity target) {
		if (!isEnabled() || target == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && target == mc.player) {
			return;
		}
		if (playersOnly.isEnabled() && !(target instanceof Player)) {
			return;
		}
		boolean crit = mc != null && mc.player != null
				&& mc.player.fallDistance > 0.0f
				&& !mc.player.onGround()
				&& !mc.player.onClimbable()
				&& !mc.player.isInWater()
				&& !mc.player.isPassenger();
		trigger(nowMs(), crit);
		playHitSound(mc, crit);
	}

	/** Records a hit timestamp (milliseconds). Exposed for deterministic testing. */
	public void trigger(long timestampMs) {
		trigger(timestampMs, false);
	}

	/** Records a hit timestamp with optional critical-hit flag. */
	public void trigger(long timestampMs, boolean crit) {
		this.lastHitMs = timestampMs;
		this.lastHitCrit = crit;
	}

	public long lastHitMs() {
		return lastHitMs;
	}

	public boolean lastHitCrit() {
		return lastHitCrit;
	}

	private void playHitSound(Minecraft mc, boolean crit) {
		if (mc == null || mc.getSoundManager() == null || sound.is("None")) {
			return;
		}
		SoundEvent event = switch (sound.get()) {
			case "Bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
			case "Amethyst" -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case "Note Pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
			case "Orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
			default -> null;
		};
		if (event != null) {
			float p = crit && critHighlight.isEnabled() ? critPitch.floatValue() : pitch.floatValue();
			mc.getSoundManager().play(SimpleSoundInstance.forUI(event, p, volume.floatValue() / 100.0f));
		}
	}

	/** Draws the animated hitmarker centered on the crosshair via {@link Render2D}. */
	public void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (lastHitMs < 0L) {
			return;
		}
		long elapsed = nowMs() - lastHitMs;
		long dur = duration.intValue();
		float alpha = decayAlpha(elapsed, dur) * (opacity.floatValue() / 100.0f);
		if (alpha <= 0.005f) {
			if (elapsed >= dur) {
				lastHitMs = -1L;
				lastHitCrit = false;
			}
			return;
		}

		boolean isCrit = lastHitCrit && critHighlight.isEnabled();
		float scaleMult = isCrit ? critScale.floatValue() : 1.0f;
		float cx = g.guiWidth() / 2.0f;
		float cy = g.guiHeight() / 2.0f;
		float armLen = size.floatValue() * scaleMult;
		float armGap = (gap.floatValue() + expandOffset(elapsed, dur, expandAmount.floatValue())) * scaleMult;
		float armThick = thickness.floatValue();
		float r = armThick / 2.0f;

		int base = resolveColor(isCrit);
		int fill = ColorUtil.multiplyAlpha(base, alpha);
		int shadow = ColorUtil.withAlpha(0x000000, Math.round(alpha * 135f));

		if (shape.is("Circle")) {
			float rad = Math.max(2f, armGap + armLen * 0.55f);
			if (outline.isEnabled()) {
				Render2D.outline(g, cx - rad - 0.5f, cy - rad - 0.5f, (rad + 0.5f) * 2f, (rad + 0.5f) * 2f, rad + 0.5f, armThick + 1f, shadow);
			}
			Render2D.outline(g, cx - rad, cy - rad, rad * 2f, rad * 2f, rad, armThick, fill);
			return;
		}

		if (shape.is("Diamond")) {
			float side = Math.max(3f, (armGap + armLen * 0.65f) * 1.414f);
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate((float) Math.toRadians(45.0));
			if (outline.isEnabled()) {
				Render2D.outline(g, -side / 2f - 0.5f, -side / 2f - 0.5f, side + 1f, side + 1f, 1f, armThick + 1f, shadow);
			}
			Render2D.outline(g, -side / 2f, -side / 2f, side, side, 0.5f, armThick, fill);
			g.pose().popMatrix();
			return;
		}

		double baseAngle = shape.is("Cross") ? 0.0 : 45.0;
		for (int i = 0; i < 4; i++) {
			float angle = (float) Math.toRadians(baseAngle + 90.0 * i);
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(angle);
			if (outline.isEnabled()) {
				Render2D.rect(g, armGap - 0.5f, -armThick / 2.0f - 0.5f, armLen + 1.0f, armThick + 1.0f, r + 0.5f, shadow);
			}
			Render2D.rect(g, armGap, -armThick / 2.0f, armLen, armThick, r, fill);
			g.pose().popMatrix();
		}
	}

	private int resolveColor(boolean crit) {
		if (crit) {
			return critColor.argb();
		}
		if (useAccent.isEnabled() && VisualClient.get() != null) {
			return Theme.accent() | 0xFF000000;
		}
		return color.argb();
	}

	/** Pure math: smooth quadratic ease-out alpha in [0, 1] over the hitmarker lifetime. */
	public static float decayAlpha(long elapsedMs, long durationMs) {
		if (elapsedMs < 0L || durationMs <= 0L || elapsedMs >= durationMs) {
			return 0.0f;
		}
		float t = elapsedMs / (float) durationMs;
		float inv = 1.0f - t;
		return inv * inv;
	}

	/** Pure math: subtle outward kick distance (in GUI units) as the hitmarker fades. */
	public static float expandOffset(long elapsedMs, long durationMs) {
		return expandOffset(elapsedMs, durationMs, 2.5f);
	}

	/** Pure math: configurable outward kick distance as the hitmarker fades. */
	public static float expandOffset(long elapsedMs, long durationMs, float maxExpand) {
		if (elapsedMs <= 0L || durationMs <= 0L || maxExpand <= 0f) {
			return 0.0f;
		}
		float t = Math.min(1.0f, elapsedMs / (float) durationMs);
		float easeOut = 1.0f - (1.0f - t) * (1.0f - t);
		return easeOut * maxExpand;
	}

	private static long nowMs() {
		return System.nanoTime() / 1_000_000L;
	}

	@Override
	protected void onDisable() {
		lastHitMs = -1L;
		lastHitCrit = false;
	}
}
