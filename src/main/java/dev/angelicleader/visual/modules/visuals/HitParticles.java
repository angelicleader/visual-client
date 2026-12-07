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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Bursts of 3D glowing cubes and octahedrons spawned when attacking entities, with gravity, bounce, and spin. */
public class HitParticles extends Module {
	public final ModeSetting shape = add(new ModeSetting("Shape", "Mixed", "Mixed", "Cubes", "Diamonds", "Stars"));
	public final NumberSetting count = add(new NumberSetting("Count", 14, 4, 40, 1));
	public final NumberSetting size = add(new NumberSetting("Size", 0.10, 0.04, 0.30, 0.01));
	public final NumberSetting lifetime = add(new NumberSetting("Lifetime", 1.2, 0.3, 3.0, 0.1, "s"));
	public final NumberSetting gravity = add(new NumberSetting("Gravity", 1.0, 0.0, 2.5, 0.1));
	public final NumberSetting spread = add(new NumberSetting("Spread", 1.0, 0.3, 2.5, 0.1));
	public final NumberSetting bounce = add(new NumberSetting("Bounce", 0.60, 0.0, 0.95, 0.05));
	public final NumberSetting spinSpeed = add(new NumberSetting("Spin Speed", 1.0, 0.0, 3.0, 0.1));
	public final BoolSetting glowBloom = add(new BoolSetting("Glow Bloom", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));

	private static final int MAX_PARTICLES = 320;

	/** Collision predicate used by the pure-Java physics stepper (allows headless unit testing). */
	@FunctionalInterface
	public interface SolidCheck {
		boolean isSolid(double x, double y, double z);
	}

	/** Mutable 3D particle state with previous-tick position for smooth render interpolation. */
	public static final class Particle {
		public double prevX, prevY, prevZ;
		public double x, y, z;
		public double vx, vy, vz;
		public float prevRotX, prevRotY, prevRotZ;
		public float rotX, rotY, rotZ;
		public final float vRotX, vRotY, vRotZ;
		public final boolean octahedron;
		public final float tintShift;
		public int ageTicks;
		public final int maxAgeTicks;

		public Particle(double x, double y, double z, double vx, double vy, double vz,
				float vRotX, float vRotY, float vRotZ, boolean octahedron, float tintShift, int maxAgeTicks) {
			this.x = this.prevX = x;
			this.y = this.prevY = y;
			this.z = this.prevZ = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.vRotX = vRotX;
			this.vRotY = vRotY;
			this.vRotZ = vRotZ;
			this.octahedron = octahedron;
			this.tintShift = tintShift;
			this.maxAgeTicks = Math.max(1, maxAgeTicks);
		}
	}

	private final List<Particle> particles = new ArrayList<>();
	private final Random rng = new Random();

	public HitParticles() {
		super("Hit Particles", "3D glowing particle bursts when hitting entities", Category.VISUALS);
	}

	/** Pure-Java single-tick physics step: drag, gravity, axis-separated bounce, and 3D spin. */
	public static void stepParticle(Particle p, double gravityScale, SolidCheck solid) {
		stepParticle(p, gravityScale, 0.58, solid);
	}

	/** Pure-Java single-tick physics step with configurable bounce restitution. */
	public static void stepParticle(Particle p, double gravityScale, double bounceFactor, SolidCheck solid) {
		p.prevX = p.x;
		p.prevY = p.y;
		p.prevZ = p.z;
		p.prevRotX = p.rotX;
		p.prevRotY = p.rotY;
		p.prevRotZ = p.rotZ;

		double wallBounce = Math.max(0.0, Math.min(0.95, bounceFactor * 0.95));
		double floorBounce = Math.max(0.0, Math.min(0.95, bounceFactor));

		p.vy -= 0.032 * gravityScale;
		p.vx *= 0.965;
		p.vy *= 0.965;
		p.vz *= 0.965;

		double nx = p.x + p.vx;
		if (solid != null && solid.isSolid(nx, p.y, p.z)) {
			p.vx = -p.vx * wallBounce;
		} else {
			p.x = nx;
		}

		double ny = p.y + p.vy;
		if (solid != null && solid.isSolid(p.x, ny, p.z)) {
			p.vy = -p.vy * floorBounce;
			p.vx *= 0.78;
			p.vz *= 0.78;
		} else {
			p.y = ny;
		}

		double nz = p.z + p.vz;
		if (solid != null && solid.isSolid(p.x, p.y, nz)) {
			p.vz = -p.vz * wallBounce;
		} else {
			p.z = nz;
		}

		p.rotX += p.vRotX;
		p.rotY += p.vRotY;
		p.rotZ += p.vRotZ;
		p.ageTicks++;
	}

	/** Smooth alpha fade curve for a particle of fractional age {@code ageTicks / maxAgeTicks}. */
	public static float fadeAlpha(float ageTicks, int maxAgeTicks) {
		if (maxAgeTicks <= 0) {
			return 0f;
		}
		float t = Math.max(0f, Math.min(1f, ageTicks / maxAgeTicks));
		float rem = 1f - t;
		return rem * rem;
	}

	/** Spawns a burst of 3D particles at the attacked entity's torso. */
	public void onAttack(Entity target) {
		if (!isEnabled() || target == null) {
			return;
		}
		double cx = target.getX();
		double cy = target.getY() + target.getBbHeight() * 0.55;
		double cz = target.getZ();
		spawnBurst(cx, cy, cz, count.intValue(), Math.max(4, (int) Math.round(lifetime.get() * 20.0)));
	}

	/** Spawns {@code n} burst particles at the given world position (callable in tests too). */
	public void spawnBurst(double x, double y, double z, int n, int maxAgeTicks) {
		double spreadMul = spread.get();
		float spinMul = spinSpeed.floatValue();
		for (int i = 0; i < n; i++) {
			double theta = rng.nextDouble() * Math.PI * 2.0;
			double speedH = (0.06 + rng.nextDouble() * 0.16) * spreadMul;
			double vx = Math.cos(theta) * speedH;
			double vz = Math.sin(theta) * speedH;
			double vy = (0.08 + rng.nextDouble() * 0.18) * (0.65 + 0.35 * spreadMul);
			float vrx = (rng.nextFloat() - 0.5f) * 0.42f * spinMul;
			float vry = (rng.nextFloat() - 0.5f) * 0.42f * spinMul;
			float vrz = (rng.nextFloat() - 0.5f) * 0.42f * spinMul;
			boolean oct = (i & 1) == 0;
			float tint = rng.nextFloat();
			particles.add(new Particle(
					x + (rng.nextDouble() - 0.5) * 0.25,
					y + (rng.nextDouble() - 0.5) * 0.25,
					z + (rng.nextDouble() - 0.5) * 0.25,
					vx, vy, vz, vrx, vry, vrz, oct, tint, maxAgeTicks));
		}
		while (particles.size() > MAX_PARTICLES) {
			particles.removeFirst();
		}
	}

	@Override
	public void onTick() {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			particles.clear();
			return;
		}
		double grav = gravity.get();
		double bnc = bounce.get();
		SolidCheck solid = (sx, sy, sz) -> {
			BlockPos bp = BlockPos.containing(sx, sy, sz);
			return !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty();
		};
		Iterator<Particle> it = particles.iterator();
		while (it.hasNext()) {
			Particle p = it.next();
			stepParticle(p, grav, bnc, solid);
			if (p.ageTicks >= p.maxAgeTicks) {
				it.remove();
			}
		}
	}

	@Override
	protected void onDisable() {
		particles.clear();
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
		boolean isRainbow = rainbow.isEnabled();
		float rainbowTime = (float) ((System.currentTimeMillis() / 1000.0) * 0.25 * rainbowSpeed.get());
		int c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int c2 = secondColor.argb() | 0xFF000000;
		String shapeMode = shape.get();
		boolean bloom = glowBloom.isEnabled();
		Vector3f camRight = Visual3dGeo.cameraRight(camera);
		Vector3f camUp = Visual3dGeo.cameraUp(camera);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			Quaternionf q = new Quaternionf();
			Vector3f tmp = new Vector3f();
			for (Particle p : particles) {
				float alpha = fadeAlpha(p.ageTicks + pt, p.maxAgeTicks);
				if (alpha <= 0.01f) {
					continue;
				}
				float lifeFrac = Math.min(1f, (p.ageTicks + pt) / p.maxAgeTicks);
				float scale = baseSize * (0.45f + 0.55f * (1f - lifeFrac * 0.7f));
				float cx = (float) (Mth.lerp(pt, p.prevX, p.x) - cam.x);
				float cy = (float) (Mth.lerp(pt, p.prevY, p.y) - cam.y);
				float cz = (float) (Mth.lerp(pt, p.prevZ, p.z) - cam.z);

				int baseColor = isRainbow
						? FxGeometry.rainbow(rainbowTime + p.tintShift)
						: WorldGeometry.lerpColor(c1, c2, p.tintShift);
				// Soft glowing bloom behind the 3D shard
				if (bloom) {
					Visual3dGeo.glowOrb(pose, buf, cx, cy, cz, camRight, camUp, scale * 1.9f, baseColor, alpha * 0.42f, 8);
				}

				float rx = Mth.lerp(pt, p.prevRotX, p.rotX);
				float ry = Mth.lerp(pt, p.prevRotY, p.rotY);
				float rz = Mth.lerp(pt, p.prevRotZ, p.rotZ);

				if ("Stars".equalsIgnoreCase(shapeMode)) {
					Visual3dGeo.glowStar(pose, buf, cx, cy, cz, camRight, camUp, scale * 1.65f, rz, baseColor, alpha * 0.95f);
					continue;
				}

				q.rotationXYZ(rx, ry, rz);

				int topCol = WorldGeometry.withAlpha(Visual3dGeo.brighten(baseColor, 0.45f), alpha * 0.92f);
				int midCol = WorldGeometry.withAlpha(baseColor, alpha * 0.85f);
				int botCol = WorldGeometry.withAlpha(WorldGeometry.lerpColor(baseColor, 0xFF101018, 0.25f), alpha * 0.8f);

				boolean drawOcta = "Diamonds".equalsIgnoreCase(shapeMode)
						|| (!"Cubes".equalsIgnoreCase(shapeMode) && p.octahedron);
				if (drawOcta) {
					emitRotatedOctahedron(pose, buf, cx, cy, cz, scale, q, tmp, topCol, midCol, botCol);
				} else {
					emitRotatedCube(pose, buf, cx, cy, cz, scale * 0.72f, q, tmp, topCol, midCol, botCol);
				}
			}
		});
	}

	private static void emitRotatedOctahedron(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, float r, Quaternionf q, Vector3f v,
			int topCol, int midCol, int botCol) {
		float h = r * 1.25f;
		float[] top = rot(q, v, 0f, h, 0f, cx, cy, cz);
		float[] bot = rot(q, v, 0f, -h, 0f, cx, cy, cz);
		float[][] eq = {
				rot(q, v, r, 0f, 0f, cx, cy, cz),
				rot(q, v, 0f, 0f, r, cx, cy, cz),
				rot(q, v, -r, 0f, 0f, cx, cy, cz),
				rot(q, v, 0f, 0f, -r, cx, cy, cz)
		};
		for (int i = 0; i < 4; i++) {
			float[] a = eq[i];
			float[] b = eq[(i + 1) & 3];
			Visual3dGeo.tri(pose, buf, top[0], top[1], top[2], topCol, a[0], a[1], a[2], midCol, b[0], b[1], b[2], midCol);
			Visual3dGeo.tri(pose, buf, bot[0], bot[1], bot[2], botCol, b[0], b[1], b[2], midCol, a[0], a[1], a[2], midCol);
		}
	}

	private static void emitRotatedCube(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, float h, Quaternionf q, Vector3f v,
			int topCol, int sideCol, int botCol) {
		float[] p000 = rot(q, v, -h, -h, -h, cx, cy, cz);
		float[] p100 = rot(q, v, h, -h, -h, cx, cy, cz);
		float[] p101 = rot(q, v, h, -h, h, cx, cy, cz);
		float[] p001 = rot(q, v, -h, -h, h, cx, cy, cz);
		float[] p010 = rot(q, v, -h, h, -h, cx, cy, cz);
		float[] p110 = rot(q, v, h, h, -h, cx, cy, cz);
		float[] p111 = rot(q, v, h, h, h, cx, cy, cz);
		float[] p011 = rot(q, v, -h, h, h, cx, cy, cz);

		Visual3dGeo.quad(pose, buf, p000[0], p000[1], p000[2], botCol, p100[0], p100[1], p100[2], botCol, p101[0], p101[1], p101[2], botCol, p001[0], p001[1], p001[2], botCol);
		Visual3dGeo.quad(pose, buf, p010[0], p010[1], p010[2], topCol, p011[0], p011[1], p011[2], topCol, p111[0], p111[1], p111[2], topCol, p110[0], p110[1], p110[2], topCol);
		Visual3dGeo.quad(pose, buf, p000[0], p000[1], p000[2], sideCol, p010[0], p010[1], p010[2], topCol, p110[0], p110[1], p110[2], topCol, p100[0], p100[1], p100[2], sideCol);
		Visual3dGeo.quad(pose, buf, p001[0], p001[1], p001[2], sideCol, p101[0], p101[1], p101[2], sideCol, p111[0], p111[1], p111[2], topCol, p011[0], p011[1], p011[2], topCol);
		Visual3dGeo.quad(pose, buf, p000[0], p000[1], p000[2], sideCol, p001[0], p001[1], p001[2], sideCol, p011[0], p011[1], p011[2], topCol, p010[0], p010[1], p010[2], topCol);
		Visual3dGeo.quad(pose, buf, p100[0], p100[1], p100[2], sideCol, p110[0], p110[1], p110[2], topCol, p111[0], p111[1], p111[2], topCol, p101[0], p101[1], p101[2], sideCol);
	}

	private static float[] rot(Quaternionf q, Vector3f v, float x, float y, float z, float cx, float cy, float cz) {
		v.set(x, y, z).rotate(q);
		return new float[]{cx + v.x, cy + v.y, cz + v.z};
	}
}
