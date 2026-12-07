package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Ambient 3D floating particles around the player (Fireflies, Snowflakes, Sakura, or Stars). */
public class WorldParticles extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Fireflies", "Fireflies", "Snowflakes", "Sakura", "Stars"));
	public final NumberSetting density = add(new NumberSetting("Density", 45, 10, 150, 5));
	public final NumberSetting range = add(new NumberSetting("Range", 12, 4, 28, 1));
	public final NumberSetting heightSpread = add(new NumberSetting("Vertical Span", 1.0, 0.4, 2.5, 0.1));
	public final NumberSetting size = add(new NumberSetting("Size", 0.12, 0.04, 0.35, 0.01));
	public final NumberSetting speed = add(new NumberSetting("Drift Speed", 1.0, 0.2, 3.0, 0.1));
	public final NumberSetting wind = add(new NumberSetting("Wind Strength", 1.0, 0.0, 3.0, 0.1));
	public final NumberSetting spinRate = add(new NumberSetting("Spin Speed", 1.0, 0.0, 3.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting shimmer = add(new BoolSetting("Shimmer", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));

	private static final class AmbientParticle {
		double prevX, prevY, prevZ;
		double x, y, z;
		double vx, vy, vz;
		final float phase;
		final float sizeMul;
		final float spinSpeed;
		float spin;
		int age;
		final int maxAge;

		AmbientParticle(double x, double y, double z, double vx, double vy, double vz,
				float phase, float sizeMul, float spinSpeed, int maxAge) {
			this.x = this.prevX = x;
			this.y = this.prevY = y;
			this.z = this.prevZ = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.phase = phase;
			this.sizeMul = sizeMul;
			this.spinSpeed = spinSpeed;
			this.maxAge = maxAge;
		}
	}

	private final List<AmbientParticle> particles = new ArrayList<>();
	private final Random rng = new Random();
	private int lastPlayerId = Integer.MIN_VALUE;

	public WorldParticles() {
		super("World Particles", "Ambient 3D floating particles around you", Category.VISUALS);
	}

	/** Smooth fade-in and fade-out envelope with optional sinusoidal shimmer for an ambient particle. */
	public static float envelopeAlpha(float age, int maxAge, float phase, float baseAlpha) {
		return envelopeAlpha(age, maxAge, phase, baseAlpha, true);
	}

	/** Smooth fade-in and fade-out envelope with configurable shimmer for an ambient particle. */
	public static float envelopeAlpha(float age, int maxAge, float phase, float baseAlpha, boolean shimmerEnabled) {
		if (maxAge <= 0) {
			return 0f;
		}
		float t = Math.max(0f, Math.min(1f, age / maxAge));
		float fadeIn = Math.min(1f, t / 0.16f);
		float fadeOut = Math.min(1f, (1f - t) / 0.22f);
		float shimmerMul = shimmerEnabled ? (0.72f + 0.28f * (float) Math.sin(age * 0.16 + phase)) : 1.0f;
		return Math.max(0f, Math.min(1f, baseAlpha * fadeIn * fadeOut * shimmerMul));
	}

	@Override
	public void onTick() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			particles.clear();
			lastPlayerId = Integer.MIN_VALUE;
			return;
		}
		if (player.getId() != lastPlayerId) {
			lastPlayerId = player.getId();
			particles.clear();
		}

		double r = range.get();
		double hSpread = heightSpread.get();
		double maxDistSq = Math.max(r * 1.3, r * hSpread * 1.1) * Math.max(r * 1.3, r * hSpread * 1.1);
		int targetCount = density.intValue();
		String currentMode = mode.get();
		double spdMul = speed.get();
		double windMul = wind.get();
		float spinMul = spinRate.floatValue();

		Iterator<AmbientParticle> it = particles.iterator();
		while (it.hasNext()) {
			AmbientParticle p = it.next();
			p.prevX = p.x;
			p.prevY = p.y;
			p.prevZ = p.z;

			double waveX = Math.sin(p.age * 0.08 + p.phase) * 0.012 * windMul;
			double waveZ = Math.cos(p.age * 0.07 + p.phase * 1.3) * 0.012 * windMul;
			double waveY = currentMode.equalsIgnoreCase("Fireflies") || currentMode.equalsIgnoreCase("Stars")
					? Math.sin(p.age * 0.06 + p.phase * 0.7) * 0.010 * spdMul
					: 0.0;

			p.x += p.vx * spdMul + waveX;
			p.y += p.vy * spdMul + waveY;
			p.z += p.vz * spdMul + waveZ;
			p.spin += p.spinSpeed * spinMul;
			p.age++;

			double dx = p.x - player.getX();
			double dy = p.y - (player.getY() + 1.0);
			double dz = p.z - player.getZ();
			if (p.age >= p.maxAge || dx * dx + dy * dy + dz * dz > maxDistSq) {
				it.remove();
			}
		}

		// Spawn up to 4 per tick until reaching target density so particles emerge organically
		int toSpawn = Math.min(4, targetCount - particles.size());
		for (int i = 0; i < toSpawn; i++) {
			particles.add(spawnAround(player, r, hSpread, currentMode));
		}
		while (particles.size() > targetCount) {
			particles.removeFirst();
		}
	}

	private AmbientParticle spawnAround(LocalPlayer player, double r, double hSpread, String currentMode) {
		double angle = rng.nextDouble() * Math.PI * 2.0;
		double dist = Math.sqrt(rng.nextDouble()) * r;
		double px = player.getX() + Math.cos(angle) * dist;
		double pz = player.getZ() + Math.sin(angle) * dist;
		double py;
		double vx, vy, vz;
		int maxAge = 90 + rng.nextInt(110);

		if (currentMode.equalsIgnoreCase("Snowflakes")) {
			py = player.getY() + 1.5 + rng.nextDouble() * (r * 0.65 * hSpread);
			vx = (rng.nextDouble() - 0.5) * 0.018;
			vy = -(0.025 + rng.nextDouble() * 0.028);
			vz = (rng.nextDouble() - 0.5) * 0.018;
		} else if (currentMode.equalsIgnoreCase("Sakura")) {
			py = player.getY() + 1.5 + rng.nextDouble() * (r * 0.65 * hSpread);
			vx = 0.022 + rng.nextDouble() * 0.02;
			vy = -(0.018 + rng.nextDouble() * 0.018);
			vz = (rng.nextDouble() - 0.5) * 0.02;
		} else if (currentMode.equalsIgnoreCase("Stars")) {
			py = player.getY() + 0.5 + rng.nextDouble() * (r * 0.7 * hSpread);
			vx = (rng.nextDouble() - 0.5) * 0.006;
			vy = (rng.nextDouble() - 0.5) * 0.005;
			vz = (rng.nextDouble() - 0.5) * 0.006;
		} else {
			// Fireflies
			py = player.getY() - 0.5 + rng.nextDouble() * (r * 0.5 * hSpread);
			vx = (rng.nextDouble() - 0.5) * 0.018;
			vy = (rng.nextDouble() - 0.45) * 0.012;
			vz = (rng.nextDouble() - 0.5) * 0.018;
		}

		float phase = rng.nextFloat() * (float) (Math.PI * 2.0);
		float sizeMul = 0.65f + rng.nextFloat() * 0.7f;
		float spinSpeed = (rng.nextFloat() - 0.5f) * 0.12f;
		return new AmbientParticle(px, py, pz, vx, vy, vz, phase, sizeMul, spinSpeed, maxAge);
	}

	@Override
	protected void onDisable() {
		particles.clear();
		lastPlayerId = Integer.MIN_VALUE;
	}

	public int particleCount() {
		return particles.size();
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (particles.isEmpty()) {
			return;
		}
		float pt = camera.cameraEntityPartialTicks;
		Vec3 cam = camera.pos;
		float baseSize = size.floatValue();
		float baseAlpha = opacity.floatValue() / 100f;
		String currentMode = mode.get();
		boolean doShimmer = shimmer.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		float rbTime = (float) (((System.currentTimeMillis() / 1000.0) * 0.2 * rainbowSpeed.get()) % 1.0);
		float spinMul = spinRate.floatValue();
		int userColor = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int staticRenderColor = resolveModeColor(currentMode, userColor, useAccent.isEnabled());
		Vector3f right = Visual3dGeo.cameraRight(camera);
		Vector3f up = Visual3dGeo.cameraUp(camera);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			Quaternionf petalQuat = new Quaternionf();
			Vector3f tmp = new Vector3f();
			for (AmbientParticle p : particles) {
				float a = envelopeAlpha(p.age + pt, p.maxAge, p.phase, baseAlpha, doShimmer);
				if (a <= 0.008f) {
					continue;
				}
				int renderColor = isRainbow ? FxGeometry.rainbow(rbTime + p.phase * 0.16f) : staticRenderColor;
				float cx = (float) (Mth.lerp(pt, p.prevX, p.x) - cam.x);
				float cy = (float) (Mth.lerp(pt, p.prevY, p.y) - cam.y);
				float cz = (float) (Mth.lerp(pt, p.prevZ, p.z) - cam.z);
				float r = baseSize * p.sizeMul;
				float roll = p.spin + p.spinSpeed * spinMul * pt;

				if (currentMode.equalsIgnoreCase("Snowflakes")) {
					emitSnowflake(pose, buf, cx, cy, cz, right, up, r, roll, renderColor, a);
				} else if (currentMode.equalsIgnoreCase("Sakura")) {
					emitSakuraPetal(pose, buf, cx, cy, cz, r, roll, p.phase, renderColor, a, petalQuat, tmp);
				} else if (currentMode.equalsIgnoreCase("Stars")) {
					Visual3dGeo.glowOrb(pose, buf, cx, cy, cz, right, up, r * 1.15f, renderColor, a * 0.35f, 8);
					Visual3dGeo.glowStar(pose, buf, cx, cy, cz, right, up, r * 1.35f, roll * 0.4f, renderColor, a);
				} else {
					// Fireflies
					Visual3dGeo.glowOrb(pose, buf, cx, cy, cz, right, up, r * 1.45f, renderColor, a * 0.9f, 10);
				}
			}
		});
	}

	private static int resolveModeColor(String modeName, int userColor, boolean accentEnabled) {
		if (!accentEnabled) {
			return userColor;
		}
		if (modeName.equalsIgnoreCase("Snowflakes")) {
			return WorldGeometry.lerpColor(0xFFEAF6FF, userColor, 0.22f);
		}
		if (modeName.equalsIgnoreCase("Sakura")) {
			return WorldGeometry.lerpColor(0xFFFFB2D1, userColor, 0.25f);
		}
		if (modeName.equalsIgnoreCase("Stars")) {
			return WorldGeometry.lerpColor(0xFFFFF4C2, userColor, 0.35f);
		}
		return userColor;
	}

	private static void emitSnowflake(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, Vector3f right, Vector3f up,
			float r, float roll, int color, float alpha) {
		int core = WorldGeometry.withAlpha(Visual3dGeo.brighten(color, 0.6f), alpha);
		int tip = WorldGeometry.withAlpha(color, alpha * 0.25f);
		float armW = r * 0.16f;
		// 3 crossed diamond bars = crisp 6-pointed snowflake crystal
		for (int i = 0; i < 3; i++) {
			float a = roll + i * (float) (Math.PI / 3.0);
			float ca = Mth.cos(a), sa = Mth.sin(a);
			float ax = right.x * ca + up.x * sa;
			float ay = right.y * ca + up.y * sa;
			float az = right.z * ca + up.z * sa;
			float px = -right.x * sa + up.x * ca;
			float py = -right.y * sa + up.y * ca;
			float pz = -right.z * sa + up.z * ca;

			Visual3dGeo.quad(pose, buf,
					cx - ax * r, cy - ay * r, cz - az * r, tip,
					cx - px * armW, cy - py * armW, cz - pz * armW, core,
					cx + ax * r, cy + ay * r, cz + az * r, tip,
					cx + px * armW, cy + py * armW, cz + pz * armW, core);
		}
	}

	private static void emitSakuraPetal(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, float r, float spin, float phase,
			int color, float alpha, Quaternionf q, Vector3f v) {
		q.rotationXYZ(spin * 0.8f + phase, spin * 1.1f, (float) Math.sin(spin + phase) * 0.7f);
		float w = r * 0.68f;
		float l = r * 1.15f;
		float arch = r * 0.18f;

		int baseCol = WorldGeometry.withAlpha(Visual3dGeo.brighten(color, 0.35f), alpha * 0.92f);
		int tipCol = WorldGeometry.withAlpha(color, alpha * 0.65f);

		float[] root = rot(q, v, 0f, 0f, -l * 0.6f, cx, cy, cz);
		float[] left = rot(q, v, -w, arch, 0f, cx, cy, cz);
		float[] right = rot(q, v, w, arch, 0f, cx, cy, cz);
		float[] tip = rot(q, v, 0f, -arch * 0.3f, l * 0.8f, cx, cy, cz);

		Visual3dGeo.quad(pose, buf,
				root[0], root[1], root[2], baseCol,
				left[0], left[1], left[2], baseCol,
				tip[0], tip[1], tip[2], tipCol,
				right[0], right[1], right[2], baseCol);
	}

	private static float[] rot(Quaternionf q, Vector3f v, float x, float y, float z, float cx, float cy, float cz) {
		v.set(x, y, z).rotate(q);
		return new float[]{cx + v.x, cy + v.y, cz + v.z};
	}
}
