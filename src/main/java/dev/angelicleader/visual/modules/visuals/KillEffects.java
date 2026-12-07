package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Client-side 3D visual burst when a nearby loaded {@link LivingEntity} transitions to dead / 0 HP.
 * Rendered solely with {@link RenderTypes#debugQuads()} for full Vulkan + OpenGL safety.
 */
public class KillEffects extends Module {
	private static final int MAX_ACTIVE_BURSTS = 24;

	public final ModeSetting mode = add(new ModeSetting("Mode", "Soul Rise", "Soul Rise", "Shockwave", "Starburst", "Lightning"));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.4, 2.5, 0.1, "x"));
	public final NumberSetting effectHeight = add(new NumberSetting("Height Scale", 1.0, 0.4, 2.5, 0.1, "x"));
	public final NumberSetting particleCount = add(new NumberSetting("Particle Count", 18, 8, 40, 2));
	public final NumberSetting duration = add(new NumberSetting("Duration", 1.2, 0.4, 3.0, 0.1, "s"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 95, 20, 100, 5, "%"));
	public final NumberSetting maxRange = add(new NumberSetting("Max Range", 64, 12, 128, 4, "m"));
	public final BoolSetting playersOnly = add(new BoolSetting("Players Only", false));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF)
			.visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final BoolSetting twoTone = add(new BoolSetting("Two-Tone Gradient", false).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5CE1E6)
			.visibleWhen(() -> !rainbow.isEnabled() && twoTone.isEnabled()));
	public final BoolSetting soundCue = add(new BoolSetting("Kill Sound", false));
	public final ModeSetting soundStyle = add(new ModeSetting("Sound Style", "Orb", "Orb", "Bell", "Amethyst", "Thunder")
			.visibleWhen(soundCue::isEnabled));
	public final NumberSetting soundVolume = add(new NumberSetting("Sound Volume", 60, 10, 100, 5, "%")
			.visibleWhen(soundCue::isEnabled));

	private record Burst(double x, double y, double z, float entityHeight, String mode, long startMs, long durationMs,
			float scale, float heightScale, int count, float opacity, int color, int secondColor, boolean twoTone, long seed) {
	}

	private final List<Burst> bursts = new ArrayList<>();
	private Map<Integer, Boolean> wasAlive = new HashMap<>();
	private ClientLevel trackedLevel;

	public KillEffects() {
		super("Kill Effects", "Client-side 3D visual burst when nearby entities die", Category.VISUALS);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc == null ? null : mc.level;
		if (level == null || mc.player == null) {
			wasAlive.clear();
			bursts.clear();
			trackedLevel = null;
			return;
		}
		if (trackedLevel != level) {
			wasAlive.clear();
			bursts.clear();
			trackedLevel = level;
		}

		long now = nowMs();
		Vec3 playerPos = mc.player.position();
		double maxRangeSq = maxRange.get() * maxRange.get();
		Map<Integer, Boolean> nextAlive = new HashMap<>(Math.max(16, wasAlive.size()));

		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || living == mc.player) {
				continue;
			}
			if (playersOnly.isEnabled() && !(living instanceof Player)) {
				continue;
			}
			if (living.position().distanceToSqr(playerPos) > maxRangeSq) {
				continue;
			}
			int id = living.getId();
			boolean alive = living.isAlive() && !living.isDeadOrDying() && living.getHealth() > 0f;
			if (detectDeathTransition(wasAlive.get(id), alive)) {
				spawnBurst(living.getX(), living.getY(), living.getZ(), Math.max(0.6f, living.getBbHeight()), now, id * 31L ^ now);
				playKillSound(mc);
			}
			nextAlive.put(id, alive);
		}
		wasAlive = nextAlive;
		pruneExpired(now);
	}

	private void playKillSound(Minecraft mc) {
		if (!soundCue.isEnabled() || mc == null || mc.getSoundManager() == null) {
			return;
		}
		SoundEvent event = switch (soundStyle.get()) {
			case "Bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
			case "Amethyst" -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case "Thunder" -> SoundEvents.LIGHTNING_BOLT_THUNDER;
			default -> SoundEvents.EXPERIENCE_ORB_PICKUP;
		};
		float pitch = soundStyle.is("Thunder") ? 0.9f : 1.15f;
		mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, soundVolume.floatValue() / 100.0f));
	}

	public void spawnBurst(double x, double y, double z, float entityHeight, long nowMs, long seed) {
		long durMs = Math.max(200L, Math.round(duration.get() * 1000.0));
		int primary = resolveColor(nowMs);
		int secondary = twoTone.isEnabled() && !rainbow.isEnabled()
				? (secondColor.argb() | 0xFF000000)
				: WorldGeometry.lerpColor(primary, 0xFFFFFFFF, 0.45f);
		bursts.add(new Burst(x, y, z, entityHeight, mode.get(), nowMs, durMs, scale.floatValue(),
				effectHeight.floatValue(), particleCount.intValue(), opacity.floatValue() / 100.0f,
				primary, secondary, twoTone.isEnabled() && !rainbow.isEnabled(), seed));
		while (bursts.size() > MAX_ACTIVE_BURSTS) {
			bursts.removeFirst();
		}
	}

	public int activeBurstCount() {
		return bursts.size();
	}

	private void pruneExpired(long now) {
		Iterator<Burst> it = bursts.iterator();
		while (it.hasNext()) {
			Burst b = it.next();
			if (now - b.startMs >= b.durationMs) {
				it.remove();
			}
		}
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (bursts.isEmpty()) {
			return;
		}
		long now = nowMs();
		pruneExpired(now);
		if (bursts.isEmpty()) {
			return;
		}
		List<Burst> snapshot = List.copyOf(bursts);
		Vec3 cam = camera.pos;
		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Burst b : snapshot) {
				float t = burstProgress(now - b.startMs, b.durationMs);
				if (t < 0f || t >= 1f) {
					continue;
				}
				float ox = (float) (b.x - cam.x);
				float oy = (float) (b.y - cam.y);
				float oz = (float) (b.z - cam.z);
				int activeColor = b.twoTone ? WorldGeometry.lerpColor(b.color, b.secondColor, t) : b.color;
				switch (b.mode) {
					case "Shockwave" -> renderShockwave(pose, buf, ox, oy, oz, b.scale, b.heightScale, b.opacity, activeColor, b.secondColor, t);
					case "Starburst" -> renderStarburst(pose, buf, ox, oy + b.entityHeight * 0.5f, oz, b.scale, b.heightScale, b.count, b.opacity, activeColor, b.secondColor, b.seed, t);
					case "Lightning" -> renderLightning(pose, buf, ox, oy, oz, b.scale, b.heightScale, b.count, b.opacity, activeColor, b.seed, t);
					default -> renderSoulRise(pose, buf, ox, oy, oz, b.scale, b.heightScale, b.opacity, activeColor, b.secondColor, t);
				}
			}
		});
	}

	private static void renderSoulRise(PoseStack.Pose pose, VertexConsumer buf, float ox, float oy, float oz,
			float sc, float hScale, float op, int baseColor, int accentColor, float t) {
		float easeOut = 1f - (1f - t) * (1f - t);
		float fade = (1f - t) * (1f - t * 0.35f) * op;
		float columnHeight = (1.6f + 3.6f * easeOut) * sc * hScale;
		float baseY = oy + easeOut * 0.55f * sc * hScale;
		float radius = (0.32f + 0.14f * (1f - easeOut)) * sc;
		int segs = 16;

		int coreCol = accentColor;
		int botCol = WorldGeometry.withAlpha(coreCol, 0.72f * fade);
		int topCol = WorldGeometry.withAlpha(baseColor, 0.04f * fade);
		for (int i = 0; i < segs; i++) {
			float a0 = (float) (i * Math.PI * 2.0 / segs);
			float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
			float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			WorldGeometry.quad(pose, buf,
					new float[]{ox + c0 * radius, baseY, oz + s0 * radius},
					new float[]{ox + c1 * radius, baseY, oz + s1 * radius},
					new float[]{ox + c1 * radius * 0.55f, baseY + columnHeight, oz + s1 * radius * 0.55f},
					new float[]{ox + c0 * radius * 0.55f, baseY + columnHeight, oz + s0 * radius * 0.55f},
					botCol, botCol, topCol, topCol);
		}

		// Two rising luminous halo rings
		for (int ring = 0; ring < 2; ring++) {
			float rt = Math.min(1f, t * 1.15f - ring * 0.18f);
			if (rt <= 0f) {
				continue;
			}
			float rEase = 1f - (1f - rt) * (1f - rt);
			float ringY = oy + (0.2f + rEase * 3.2f * sc * hScale);
			float outerR = (0.45f + rEase * 0.95f) * sc;
			float innerR = Math.max(0.05f, outerR - 0.14f * sc);
			float rAlpha = (1f - rt) * 0.75f * op;
			drawRing(pose, buf, ox, ringY, oz, innerR, outerR, 24,
					WorldGeometry.withAlpha(coreCol, rAlpha), WorldGeometry.withAlpha(baseColor, rAlpha * 0.25f));
		}
	}

	private static void renderShockwave(PoseStack.Pose pose, VertexConsumer buf, float ox, float oy, float oz,
			float sc, float hScale, float op, int baseColor, int brightColor, float t) {
		float easeOut = 1f - (float) Math.pow(1f - t, 3.0);
		float fade = (1f - t) * op;
		float outerR = (0.25f + 3.4f * easeOut) * sc;
		float band = (0.42f * (1f - t * 0.55f)) * sc;
		float innerR = Math.max(0.04f, outerR - band);

		drawRing(pose, buf, ox, oy + 0.06f, oz, innerR, outerR, 32,
				WorldGeometry.withAlpha(baseColor, 0.12f * fade),
				WorldGeometry.withAlpha(brightColor, 0.85f * fade));

		// Secondary trailing inner ring
		float innerOuter = Math.max(0.1f, outerR * 0.62f);
		float innerInner = Math.max(0.03f, innerOuter - band * 0.5f);
		drawRing(pose, buf, ox, oy + 0.09f, oz, innerInner, innerOuter, 28,
				WorldGeometry.withAlpha(baseColor, 0.06f * fade),
				WorldGeometry.withAlpha(baseColor, 0.45f * fade));

		// Short vertical shock rim rising along the wave front
		float rimH = (0.45f * fade) * sc * hScale;
		if (rimH > 0.02f) {
			int rimBot = WorldGeometry.withAlpha(brightColor, 0.65f * fade);
			int rimTop = WorldGeometry.withAlpha(baseColor, 0.0f);
			int segs = 28;
			for (int i = 0; i < segs; i++) {
				float a0 = (float) (i * Math.PI * 2.0 / segs);
				float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
				float x0 = ox + Mth.cos(a0) * outerR, z0 = oz + Mth.sin(a0) * outerR;
				float x1 = ox + Mth.cos(a1) * outerR, z1 = oz + Mth.sin(a1) * outerR;
				WorldGeometry.quad(pose, buf,
						new float[]{x0, oy + 0.06f, z0},
						new float[]{x1, oy + 0.06f, z1},
						new float[]{x1, oy + 0.06f + rimH, z1},
						new float[]{x0, oy + 0.06f + rimH, z0},
						rimBot, rimBot, rimTop, rimTop);
			}
		}
	}

	private static void renderStarburst(PoseStack.Pose pose, VertexConsumer buf, float ox, float oy, float oz,
			float sc, float hScale, int particleCount, float op, int baseColor, int brightColor, long seed, float t) {
		float easeOut = 1f - (1f - t) * (1f - t);
		float fade = (1f - t) * op;
		int count = Math.max(4, particleCount);

		for (int i = 0; i < count; i++) {
			float yDir = 1f - (i / (float) (count - 1)) * 1.6f; // biased slightly upward
			float radiusAtY = (float) Math.sqrt(Math.max(0.05, 1.0 - Math.min(0.95, yDir * yDir * 0.7)));
			float theta = (float) (i * 2.399963229728653 + (seed & 0xFF) * 0.05);
			float speed = (1.3f + ((i * 37 + (int) seed) & 7) * 0.18f) * sc;

			float dx = Mth.cos(theta) * radiusAtY * speed * easeOut;
			float dz = Mth.sin(theta) * radiusAtY * speed * easeOut;
			float dy = (yDir * speed * hScale * easeOut) - (1.25f * t * t * sc);

			float half = (0.10f * (1f - 0.7f * t)) * sc;
			if (half <= 0.005f) {
				continue;
			}
			int c = WorldGeometry.withAlpha((i & 1) == 0 ? brightColor : baseColor, 0.90f * fade);
			AABB box = new AABB(ox + dx - half, oy + dy - half, oz + dz - half, ox + dx + half, oy + dy + half, oz + dz + half);
			WorldGeometry.box(pose, buf, box, c);
		}
	}

	private static void renderLightning(PoseStack.Pose pose, VertexConsumer buf, float ox, float oy, float oz,
			float sc, float hScale, int detail, float op, int baseColor, long seed, float t) {
		float flicker = 0.65f + 0.35f * Mth.sin(t * 42.0f + (seed & 15));
		float fade = (1f - t) * (1f - t * 0.4f) * flicker * op;
		int segs = Math.max(6, Math.min(20, detail / 2));
		float totalH = 14.0f * sc * hScale;

		float[] px = new float[segs + 1];
		float[] py = new float[segs + 1];
		float[] pz = new float[segs + 1];
		for (int i = 0; i <= segs; i++) {
			float frac = i / (float) segs;
			py[i] = oy + frac * totalH;
			if (i == 0 || i == segs) {
				px[i] = ox;
				pz[i] = oz;
			} else {
				float jitter = 0.55f * sc * (1f - Math.abs(frac - 0.5f) * 0.6f);
				px[i] = ox + pseudoSigned(seed, i * 2 + 1) * jitter;
				pz[i] = oz + pseudoSigned(seed, i * 2 + 2) * jitter;
			}
		}

		int coreCol = WorldGeometry.withAlpha(0xFFFFFFFF, 0.95f * fade);
		int glowCol = WorldGeometry.withAlpha(baseColor, 0.52f * fade);
		float coreW = 0.075f * sc * (1f - 0.4f * t);
		float glowW = 0.24f * sc * (1f - 0.3f * t);

		for (int i = 0; i < segs; i++) {
			drawBoltSegment(pose, buf, px[i], py[i], pz[i], px[i + 1], py[i + 1], pz[i + 1], glowW, glowCol);
			drawBoltSegment(pose, buf, px[i], py[i], pz[i], px[i + 1], py[i + 1], pz[i + 1], coreW, coreCol);
		}

		// Ground impact flash ring
		float flashR = (0.35f + 1.5f * (1f - (1f - t) * (1f - t))) * sc;
		drawRing(pose, buf, ox, oy + 0.07f, oz, Math.max(0.05f, flashR - 0.22f * sc), flashR, 24,
				WorldGeometry.withAlpha(baseColor, 0.1f * fade),
				WorldGeometry.withAlpha(0xFFFFFFFF, 0.8f * fade));
	}

	private static void drawBoltSegment(PoseStack.Pose pose, VertexConsumer buf,
			float x0, float y0, float z0, float x1, float y1, float z1, float w, int color) {
		// Two orthogonal vertical ribbons so the bolt looks volumetric from every camera yaw
		WorldGeometry.quad(pose, buf,
				new float[]{x0 - w, y0, z0}, new float[]{x0 + w, y0, z0},
				new float[]{x1 + w, y1, z1}, new float[]{x1 - w, y1, z1},
				color, color, color, color);
		WorldGeometry.quad(pose, buf,
				new float[]{x0, y0, z0 - w}, new float[]{x0, y0, z0 + w},
				new float[]{x1, y1, z1 + w}, new float[]{x1, y1, z1 - w},
				color, color, color, color);
	}

	private static void drawRing(PoseStack.Pose pose, VertexConsumer buf, float cx, float cy, float cz,
			float innerR, float outerR, int segs, int innerCol, int outerCol) {
		for (int i = 0; i < segs; i++) {
			float a0 = (float) (i * Math.PI * 2.0 / segs);
			float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
			float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			WorldGeometry.quad(pose, buf,
					new float[]{cx + c0 * innerR, cy, cz + s0 * innerR},
					new float[]{cx + c1 * innerR, cy, cz + s1 * innerR},
					new float[]{cx + c1 * outerR, cy, cz + s1 * outerR},
					new float[]{cx + c0 * outerR, cy, cz + s0 * outerR},
					innerCol, innerCol, outerCol, outerCol);
		}
	}

	private static float pseudoSigned(long seed, int index) {
		long h = seed ^ (index * 0x9E3779B97F4A7C15L);
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		h ^= (h >>> 31);
		return ((h & 0xFFFF) / 32767.5f) - 1.0f;
	}

	private int resolveColor(long nowMs) {
		if (rainbow.isEnabled()) {
			float hue = (float) ((nowMs * 0.0002) % 1.0);
			return SkyColor.hsbToRgb(hue, 0.85f, 1.0f);
		}
		if (useAccent.isEnabled() && VisualClient.get() != null) {
			return Theme.accent() | 0xFF000000;
		}
		return color.argb() | 0xFF000000;
	}

	/** Pure helper: returns normalized lifetime progress in [0, 1], or -1 if expired/invalid. */
	public static float burstProgress(long elapsedMs, long durationMs) {
		if (elapsedMs < 0L || durationMs <= 0L || elapsedMs >= durationMs) {
			return -1.0f;
		}
		return elapsedMs / (float) durationMs;
	}

	/** Pure helper: returns true only when a tracked entity transitions from alive to dead. */
	public static boolean detectDeathTransition(Boolean previouslyAlive, boolean currentlyAlive) {
		return Boolean.TRUE.equals(previouslyAlive) && !currentlyAlive;
	}

	private static long nowMs() {
		return System.nanoTime() / 1_000_000L;
	}

	@Override
	protected void onDisable() {
		wasAlive.clear();
		bursts.clear();
		trackedLevel = null;
	}
}
