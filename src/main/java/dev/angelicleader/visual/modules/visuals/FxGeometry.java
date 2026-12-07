package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Shared Vulkan+OpenGL-safe 3D geometry primitives built purely on {@code RenderTypes.debugQuads()}
 * (position + colour quads, translucent, no cull).
 */
final class FxGeometry {
	private FxGeometry() {
	}

	/** Resolves Theme accent safely (with fallback when called outside a running client, e.g. unit tests). */
	static int resolveColor(boolean useAccent, int fallbackArgb) {
		if (!useAccent) {
			return fallbackArgb | 0xFF000000;
		}
		if (VisualClient.get() != null) {
			return Theme.accent() | 0xFF000000;
		}
		return 0xFFB48CFF;
	}

	/** Zero-allocation quad emission for {@code RenderTypes.debugQuads()}. */
	static void quad(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az,
			float bx, float by, float bz,
			float cx, float cy, float cz,
			float dx, float dy, float dz,
			int ca, int cb, int cc, int cd) {
		buf.addVertex(pose, ax, ay, az).setColor(ca);
		buf.addVertex(pose, bx, by, bz).setColor(cb);
		buf.addVertex(pose, cx, cy, cz).setColor(cc);
		buf.addVertex(pose, dx, dy, dz).setColor(cd);
	}

	/** Uniform-colour quad convenience helper. */
	static void quad(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az,
			float bx, float by, float bz,
			float cx, float cy, float cz,
			float dx, float dy, float dz,
			int color) {
		quad(pose, buf, ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, color, color, color, color);
	}

	/**
	 * Emits a 3D cross-ribbon beam between A and B using two perpendicular quads, so lines look crisp and
	 * consistent on both Vulkan and OpenGL regardless of hardware line-width support.
	 */
	static void beam(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az,
			float bx, float by, float bz,
			float halfWidth, int colorA, int colorB) {
		float dx = bx - ax;
		float dy = by - ay;
		float dz = bz - az;
		float lenSq = dx * dx + dy * dy + dz * dz;
		if (lenSq < 1.0E-8f || halfWidth <= 0f) {
			return;
		}
		float invLen = 1f / (float) Math.sqrt(lenSq);
		float tx = dx * invLen;
		float ty = dy * invLen;
		float tz = dz * invLen;

		// Pick a stable reference vector not parallel to tangent
		float rx, ry, rz;
		if (Math.abs(ty) < 0.9f) {
			rx = 0f;
			ry = 1f;
			rz = 0f;
		} else {
			rx = 1f;
			ry = 0f;
			rz = 0f;
		}
		// u = normalize(t x ref)
		float ux = ty * rz - tz * ry;
		float uy = tz * rx - tx * rz;
		float uz = tx * ry - ty * rx;
		float uInv = halfWidth / (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
		ux *= uInv;
		uy *= uInv;
		uz *= uInv;

		// v = (t x u) normalized to halfWidth
		float vx = ty * uz - tz * uy;
		float vy = tz * ux - tx * uz;
		float vz = tx * uy - ty * ux;
		float vLen = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
		if (vLen > 1.0E-6f) {
			float vInv = halfWidth / vLen;
			vx *= vInv;
			vy *= vInv;
			vz *= vInv;
		}

		// Ribbon 1 along u
		quad(pose, buf,
				ax - ux, ay - uy, az - uz,
				ax + ux, ay + uy, az + uz,
				bx + ux, by + uy, bz + uz,
				bx - ux, by - uy, bz - uz,
				colorA, colorA, colorB, colorB);
		// Ribbon 2 along v
		quad(pose, buf,
				ax - vx, ay - vy, az - vz,
				ax + vx, ay + vy, az + vz,
				bx + vx, by + vy, bz + vz,
				bx - vx, by - vy, bz - vz,
				colorA, colorA, colorB, colorB);
	}

	/** Emits all 12 edges of an AABB as slim 3D beams (Vulkan + OpenGL safe). */
	static void boxWireframe(PoseStack.Pose pose, VertexConsumer buf, AABB box, float halfWidth, int color) {
		float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
		float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;
		// Bottom 4
		beam(pose, buf, x0, y0, z0, x1, y0, z0, halfWidth, color, color);
		beam(pose, buf, x1, y0, z0, x1, y0, z1, halfWidth, color, color);
		beam(pose, buf, x1, y0, z1, x0, y0, z1, halfWidth, color, color);
		beam(pose, buf, x0, y0, z1, x0, y0, z0, halfWidth, color, color);
		// Top 4
		beam(pose, buf, x0, y1, z0, x1, y1, z0, halfWidth, color, color);
		beam(pose, buf, x1, y1, z0, x1, y1, z1, halfWidth, color, color);
		beam(pose, buf, x1, y1, z1, x0, y1, z1, halfWidth, color, color);
		beam(pose, buf, x0, y1, z1, x0, y1, z0, halfWidth, color, color);
		// Vertical 4
		beam(pose, buf, x0, y0, z0, x0, y1, z0, halfWidth, color, color);
		beam(pose, buf, x1, y0, z0, x1, y1, z0, halfWidth, color, color);
		beam(pose, buf, x1, y0, z1, x1, y1, z1, halfWidth, color, color);
		beam(pose, buf, x0, y0, z1, x0, y1, z1, halfWidth, color, color);
	}

	/** Emits a horizontal flat ring at (cx, cy, cz). */
	static void ring(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz,
			float innerRadius, float outerRadius, int segments,
			int innerColor, int outerColor) {
		for (int i = 0; i < segments; i++) {
			float a0 = (float) (i * Math.PI * 2.0 / segments);
			float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
			float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			quad(pose, buf,
					cx + c0 * innerRadius, cy, cz + s0 * innerRadius,
					cx + c0 * outerRadius, cy, cz + s0 * outerRadius,
					cx + c1 * outerRadius, cy, cz + s1 * outerRadius,
					cx + c1 * innerRadius, cy, cz + s1 * innerRadius,
					innerColor, outerColor, outerColor, innerColor);
		}
	}

	/** Emits a translucent vertical cylinder / tapered pillar. */
	static void verticalCylinder(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float y0, float cz,
			float bottomRadius, float topRadius, float height, int segments,
			int bottomColor, int topColor) {
		float y1 = y0 + height;
		for (int i = 0; i < segments; i++) {
			float a0 = (float) (i * Math.PI * 2.0 / segments);
			float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
			float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			quad(pose, buf,
					cx + c0 * bottomRadius, y0, cz + s0 * bottomRadius,
					cx + c1 * bottomRadius, y0, cz + s1 * bottomRadius,
					cx + c1 * topRadius, y1, cz + s1 * topRadius,
					cx + c0 * topRadius, y1, cz + s0 * topRadius,
					bottomColor, bottomColor, topColor, topColor);
		}
	}

	/**
	 * Emits a 3D 8-faced octahedron crystal centered at (cx, cy, cz), rotated by yaw and gentle tilt pitch.
	 * Uses degenerate quads (matching ChinaHat's verified Vulkan+OpenGL pattern).
	 */
	static void octahedron(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz,
			float radius, float halfHeight, float yawRad, float tiltRad,
			int topColor, int midColor, int bottomColor) {
		float cosY = Mth.cos(yawRad), sinY = Mth.sin(yawRad);
		float cosT = Mth.cos(tiltRad), sinT = Mth.sin(tiltRad);

		// Local axes after tilt around X then yaw around Y
		// Top vertex local (0, +halfHeight, 0)
		float tx = rotateX(0f, halfHeight, 0f, cosY, sinY, cosT, sinT);
		float ty = rotateY(0f, halfHeight, 0f, cosT, sinT);
		float tz = rotateZ(0f, halfHeight, 0f, cosY, sinY, cosT, sinT);

		float topX = cx + tx, topY = cy + ty, topZ = cz + tz;
		float botX = cx - tx, botY = cy - ty, botZ = cz - tz;

		float[] ex = new float[4];
		float[] ey = new float[4];
		float[] ez = new float[4];
		float[][] eq = {{radius, 0f}, {0f, radius}, {-radius, 0f}, {0f, -radius}};
		for (int i = 0; i < 4; i++) {
			float lx = eq[i][0];
			float lz = eq[i][1];
			ex[i] = cx + rotateX(lx, 0f, lz, cosY, sinY, cosT, sinT);
			ey[i] = cy + rotateY(lx, 0f, lz, cosT, sinT);
			ez[i] = cz + rotateZ(lx, 0f, lz, cosY, sinY, cosT, sinT);
		}

		for (int i = 0; i < 4; i++) {
			int next = (i + 1) & 3;
			// Upper pyramid face
			quad(pose, buf,
					topX, topY, topZ,
					topX, topY, topZ,
					ex[next], ey[next], ez[next],
					ex[i], ey[i], ez[i],
					topColor, topColor, midColor, midColor);
			// Lower pyramid face
			quad(pose, buf,
					botX, botY, botZ,
					botX, botY, botZ,
					ex[i], ey[i], ez[i],
					ex[next], ey[next], ez[next],
					bottomColor, bottomColor, midColor, midColor);
		}
	}

	/** Convenience spinning diamond marker. */
	static void diamond(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, float size, float yawRad,
			int topColor, int bottomColor) {
		int mid = WorldGeometry.lerpColor(topColor, bottomColor, 0.5f);
		octahedron(pose, buf, cx, cy, cz, size * 0.72f, size * 1.15f, yawRad, 0f, topColor, mid, bottomColor);
	}

	private static float rotateX(float lx, float ly, float lz, float cosY, float sinY, float cosT, float sinT) {
		float y1 = ly * cosT - lz * sinT;
		float z1 = ly * sinT + lz * cosT;
		return lx * cosY + z1 * sinY;
	}

	private static float rotateY(float lx, float ly, float lz, float cosT, float sinT) {
		return ly * cosT - lz * sinT;
	}

	private static float rotateZ(float lx, float ly, float lz, float cosY, float sinY, float cosT, float sinT) {
		float z1 = ly * sinT + lz * cosT;
		return -lx * sinY + z1 * cosY;
	}

	/** Smooth vivid Pulse-style rainbow ARGB (full alpha) for hue in [0, 1). */
	static int rainbow(float hue) {
		float h = (hue % 1f + 1f) % 1f;
		float s = 0.78f;
		float v = 1.0f;
		float scaled = h * 6f;
		int sector = (int) Math.floor(scaled) % 6;
		float f = scaled - (float) Math.floor(scaled);
		float p = v * (1f - s);
		float q = v * (1f - f * s);
		float t = v * (1f - (1f - f) * s);
		float r, g, b;
		switch (sector) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		int ri = Math.round(r * 255f);
		int gi = Math.round(g * 255f);
		int bi = Math.round(b * 255f);
		return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
	}
}
