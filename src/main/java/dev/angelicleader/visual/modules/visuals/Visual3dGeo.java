package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shared Vulkan+OpenGL-safe 3D geometry builders (position+colour quads for {@code RenderTypes.debugQuads()})
 * and pure-Java visual math helpers used across the 3D Visuals batch.
 */
public final class Visual3dGeo {
	private static final float TWO_PI = (float) (Math.PI * 2.0);

	/** 3x5 bitmap glyphs (bit 2 = left column, bit 0 = right column) for world-space 3D numbers. */
	private static final int[][] DIGITS = {
			{0b111, 0b101, 0b101, 0b101, 0b111}, // 0
			{0b010, 0b110, 0b010, 0b010, 0b111}, // 1
			{0b111, 0b001, 0b111, 0b100, 0b111}, // 2
			{0b111, 0b001, 0b111, 0b001, 0b111}, // 3
			{0b101, 0b101, 0b111, 0b001, 0b001}, // 4
			{0b111, 0b100, 0b111, 0b001, 0b111}, // 5
			{0b111, 0b100, 0b111, 0b101, 0b111}, // 6
			{0b111, 0b001, 0b010, 0b010, 0b010}, // 7
			{0b111, 0b101, 0b111, 0b101, 0b111}, // 8
			{0b111, 0b101, 0b111, 0b001, 0b111}, // 9
	};
	private static final int[] GLYPH_MINUS = {0b000, 0b000, 0b111, 0b000, 0b000};
	private static final int[] GLYPH_PLUS = {0b000, 0b010, 0b111, 0b010, 0b000};
	private static final int[] GLYPH_DOT = {0b000, 0b000, 0b000, 0b000, 0b010};

	private Visual3dGeo() {
	}

	/** Returns the client accent colour (opaque) when VisualClient is running, else {@code fallback}. */
	public static int resolveColor(boolean useAccent, int fallbackArgb) {
		if (useAccent && VisualClient.get() != null) {
			return Theme.accent() | 0xFF000000;
		}
		return fallbackArgb | 0xFF000000;
	}

	/** Smooth periodic gradient between {@code c1} and {@code c2} for phase {@code t} (any real number). */
	public static int waveGradient(int c1, int c2, float t) {
		float f = (Mth.sin(t * TWO_PI) + 1f) * 0.5f;
		return WorldGeometry.lerpColor(c1, c2, f);
	}

	/** Brightens a colour slightly toward white for neon ring cores. */
	public static int brighten(int argb, float amount) {
		return WorldGeometry.lerpColor(argb, 0xFFFFFFFF, Math.max(0f, Math.min(1f, amount)));
	}

	/** Camera screen-right unit vector in world space. */
	public static Vector3f cameraRight(CameraRenderState camera) {
		Quaternionf q = camera.orientation != null ? camera.orientation : new Quaternionf();
		return new Vector3f(1f, 0f, 0f).rotate(q);
	}

	/** Camera screen-up unit vector in world space. */
	public static Vector3f cameraUp(CameraRenderState camera) {
		Quaternionf q = camera.orientation != null ? camera.orientation : new Quaternionf();
		return new Vector3f(0f, 1f, 0f).rotate(q);
	}

	/** Camera look-forward unit vector in world space. */
	public static Vector3f cameraForward(CameraRenderState camera) {
		Quaternionf q = camera.orientation != null ? camera.orientation : new Quaternionf();
		return new Vector3f(0f, 0f, -1f).rotate(q);
	}

	/** Emits a single quad directly from scalar coordinates without array allocation. */
	public static void quad(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az, int ca,
			float bx, float by, float bz, int cb,
			float cx, float cy, float cz, int cc,
			float dx, float dy, float dz, int cd) {
		buf.addVertex(pose, ax, ay, az).setColor(ca);
		buf.addVertex(pose, bx, by, bz).setColor(cb);
		buf.addVertex(pose, cx, cy, cz).setColor(cc);
		buf.addVertex(pose, dx, dy, dz).setColor(cd);
	}

	/** Emits a triangle as a degenerate quad (matches vanilla debugQuads + ChinaHat pattern). */
	public static void tri(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az, int ca,
			float bx, float by, float bz, int cb,
			float cx, float cy, float cz, int cc) {
		buf.addVertex(pose, ax, ay, az).setColor(ca);
		buf.addVertex(pose, ax, ay, az).setColor(ca);
		buf.addVertex(pose, bx, by, bz).setColor(cb);
		buf.addVertex(pose, cx, cy, cz).setColor(cc);
	}

	/**
	 * Draws a glowing gradient ring in an arbitrary plane defined by orthonormal basis vectors {@code (u, v)}
	 * centered at {@code (ox, oy, oz)}. Uses a bright core ridge flanked by soft zero-alpha inner &amp; outer glow skirts.
	 */
	public static void glowRing(PoseStack.Pose pose, VertexConsumer buf,
			float ox, float oy, float oz,
			float ux, float uy, float uz,
			float vx, float vy, float vz,
			float radius, float halfWidth, float glowExtent, int segments,
			int c1, int c2, float phase, float alpha) {
		if (alpha <= 0.003f || radius <= 0.001f || segments < 6) {
			return;
		}
		float rInnerGlow = Math.max(0.001f, radius - halfWidth - glowExtent);
		float rInnerCore = Math.max(0.001f, radius - halfWidth);
		float rOuterCore = radius + halfWidth;
		float rOuterGlow = radius + halfWidth + glowExtent;

		for (int i = 0; i < segments; i++) {
			float t0 = i / (float) segments;
			float t1 = (i + 1) / (float) segments;
			float a0 = t0 * TWO_PI;
			float a1 = t1 * TWO_PI;
			float cos0 = Mth.cos(a0), sin0 = Mth.sin(a0);
			float cos1 = Mth.cos(a1), sin1 = Mth.sin(a1);

			float d0x = ux * cos0 + vx * sin0;
			float d0y = uy * cos0 + vy * sin0;
			float d0z = uz * cos0 + vz * sin0;
			float d1x = ux * cos1 + vx * sin1;
			float d1y = uy * cos1 + vy * sin1;
			float d1z = uz * cos1 + vz * sin1;

			int base0 = waveGradient(c1, c2, t0 + phase);
			int base1 = waveGradient(c1, c2, t1 + phase);
			int core0 = WorldGeometry.withAlpha(brighten(base0, 0.25f), alpha);
			int core1 = WorldGeometry.withAlpha(brighten(base1, 0.25f), alpha);
			int edge0 = WorldGeometry.withAlpha(base0, alpha * 0.55f);
			int edge1 = WorldGeometry.withAlpha(base1, alpha * 0.55f);
			int zero0 = WorldGeometry.withAlpha(base0, 0f);
			int zero1 = WorldGeometry.withAlpha(base1, 0f);

			// Inner soft glow skirt
			if (glowExtent > 0.001f) {
				quad(pose, buf,
						ox + d0x * rInnerGlow, oy + d0y * rInnerGlow, oz + d0z * rInnerGlow, zero0,
						ox + d1x * rInnerGlow, oy + d1y * rInnerGlow, oz + d1z * rInnerGlow, zero1,
						ox + d1x * rInnerCore, oy + d1y * rInnerCore, oz + d1z * rInnerCore, edge1,
						ox + d0x * rInnerCore, oy + d0y * rInnerCore, oz + d0z * rInnerCore, edge0);
			}
			// Bright inner-to-center and center-to-outer core
			quad(pose, buf,
					ox + d0x * rInnerCore, oy + d0y * rInnerCore, oz + d0z * rInnerCore, edge0,
					ox + d1x * rInnerCore, oy + d1y * rInnerCore, oz + d1z * rInnerCore, edge1,
					ox + d1x * radius, oy + d1y * radius, oz + d1z * radius, core1,
					ox + d0x * radius, oy + d0y * radius, oz + d0z * radius, core0);
			quad(pose, buf,
					ox + d0x * radius, oy + d0y * radius, oz + d0z * radius, core0,
					ox + d1x * radius, oy + d1y * radius, oz + d1z * radius, core1,
					ox + d1x * rOuterCore, oy + d1y * rOuterCore, oz + d1z * rOuterCore, edge1,
					ox + d0x * rOuterCore, oy + d0y * rOuterCore, oz + d0z * rOuterCore, edge0);
			// Outer soft glow skirt
			if (glowExtent > 0.001f) {
				quad(pose, buf,
						ox + d0x * rOuterCore, oy + d0y * rOuterCore, oz + d0z * rOuterCore, edge0,
						ox + d1x * rOuterCore, oy + d1y * rOuterCore, oz + d1z * rOuterCore, edge1,
						ox + d1x * rOuterGlow, oy + d1y * rOuterGlow, oz + d1z * rOuterGlow, zero1,
						ox + d0x * rOuterGlow, oy + d0y * rOuterGlow, oz + d0z * rOuterGlow, zero0);
			}
		}
	}

	/** Convenience wrapper for a horizontal glowing ring in the XZ plane. */
	public static void horizontalGlowRing(PoseStack.Pose pose, VertexConsumer buf,
			float ox, float oy, float oz, float radius, float halfWidth, float glowExtent,
			int segments, int c1, int c2, float phase, float alpha) {
		glowRing(pose, buf, ox, oy, oz, 1f, 0f, 0f, 0f, 0f, 1f, radius, halfWidth, glowExtent, segments, c1, c2, phase, alpha);
	}

	/** Draws a soft glowing radial billboard orb (center bright, outer perimeter alpha 0). */
	public static void glowOrb(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, Vector3f right, Vector3f up,
			float radius, int color, float alpha, int segments) {
		if (alpha <= 0.003f || radius <= 0.001f) {
			return;
		}
		int centerColor = WorldGeometry.withAlpha(brighten(color, 0.45f), alpha);
		int midColor = WorldGeometry.withAlpha(color, alpha * 0.55f);
		int edgeColor = WorldGeometry.withAlpha(color, 0f);
		float rMid = radius * 0.45f;

		for (int i = 0; i < segments; i++) {
			float a0 = (i / (float) segments) * TWO_PI;
			float a1 = ((i + 1) / (float) segments) * TWO_PI;
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
			float c1 = Mth.cos(a1), s1 = Mth.sin(a1);

			float m0x = cx + (right.x * c0 + up.x * s0) * rMid;
			float m0y = cy + (right.y * c0 + up.y * s0) * rMid;
			float m0z = cz + (right.z * c0 + up.z * s0) * rMid;
			float m1x = cx + (right.x * c1 + up.x * s1) * rMid;
			float m1y = cy + (right.y * c1 + up.y * s1) * rMid;
			float m1z = cz + (right.z * c1 + up.z * s1) * rMid;

			float e0x = cx + (right.x * c0 + up.x * s0) * radius;
			float e0y = cy + (right.y * c0 + up.y * s0) * radius;
			float e0z = cz + (right.z * c0 + up.z * s0) * radius;
			float e1x = cx + (right.x * c1 + up.x * s1) * radius;
			float e1y = cy + (right.y * c1 + up.y * s1) * radius;
			float e1z = cz + (right.z * c1 + up.z * s1) * radius;

			tri(pose, buf, cx, cy, cz, centerColor, m0x, m0y, m0z, midColor, m1x, m1y, m1z, midColor);
			quad(pose, buf, m0x, m0y, m0z, midColor, m1x, m1y, m1z, midColor, e1x, e1y, e1z, edgeColor, e0x, e0y, e0z, edgeColor);
		}
	}

	/** Draws a 4-pointed sparkling star billboard rotated by {@code rollRad}. */
	public static void glowStar(PoseStack.Pose pose, VertexConsumer buf,
			float cx, float cy, float cz, Vector3f right, Vector3f up,
			float radius, float rollRad, int color, float alpha) {
		if (alpha <= 0.003f || radius <= 0.001f) {
			return;
		}
		int core = WorldGeometry.withAlpha(brighten(color, 0.55f), alpha);
		int tip = WorldGeometry.withAlpha(color, 0f);
		float inner = radius * 0.24f;
		int points = 8;
		for (int i = 0; i < points; i++) {
			float a0 = rollRad + (i / (float) points) * TWO_PI;
			float a1 = rollRad + ((i + 1) / (float) points) * TWO_PI;
			float r0 = (i % 2 == 0) ? radius : inner;
			float r1 = (i % 2 == 0) ? inner : radius;
			float p0x = cx + (right.x * Mth.cos(a0) + up.x * Mth.sin(a0)) * r0;
			float p0y = cy + (right.y * Mth.cos(a0) + up.y * Mth.sin(a0)) * r0;
			float p0z = cz + (right.z * Mth.cos(a0) + up.z * Mth.sin(a0)) * r0;
			float p1x = cx + (right.x * Mth.cos(a1) + up.x * Mth.sin(a1)) * r1;
			float p1y = cy + (right.y * Mth.cos(a1) + up.y * Mth.sin(a1)) * r1;
			float p1z = cz + (right.z * Mth.cos(a1) + up.z * Mth.sin(a1)) * r1;
			int col0 = (i % 2 == 0) ? tip : WorldGeometry.withAlpha(color, alpha * 0.7f);
			int col1 = (i % 2 == 0) ? WorldGeometry.withAlpha(color, alpha * 0.7f) : tip;
			tri(pose, buf, cx, cy, cz, core, p0x, p0y, p0z, col0, p1x, p1y, p1z, col1);
		}
	}

	/** Draws a 3D glowing octahedron (diamond) centered at the pose origin with vertical stretch {@code yScale}. */
	public static void octahedron(PoseStack.Pose pose, VertexConsumer buf, float radius, float yScale, int topColor, int midColor, int bottomColor) {
		float h = radius * yScale;
		float[] vx = {radius, 0f, -radius, 0f};
		float[] vz = {0f, radius, 0f, -radius};
		for (int i = 0; i < 4; i++) {
			int next = (i + 1) & 3;
			tri(pose, buf, 0f, h, 0f, topColor, vx[i], 0f, vz[i], midColor, vx[next], 0f, vz[next], midColor);
			tri(pose, buf, 0f, -h, 0f, bottomColor, vx[next], 0f, vz[next], midColor, vx[i], 0f, vz[i], midColor);
		}
	}

	/** Draws a unit-centered 3D cube of half-size {@code half} at the pose origin. */
	public static void cube(PoseStack.Pose pose, VertexConsumer buf, float half, int topColor, int sideColor, int bottomColor) {
		float n = -half, p = half;
		quad(pose, buf, n, n, n, bottomColor, p, n, n, bottomColor, p, n, p, bottomColor, n, n, p, bottomColor);
		quad(pose, buf, n, p, n, topColor, n, p, p, topColor, p, p, p, topColor, p, p, n, topColor);
		quad(pose, buf, n, n, n, sideColor, n, p, n, topColor, p, p, n, topColor, p, n, n, sideColor);
		quad(pose, buf, n, n, p, sideColor, p, n, p, sideColor, p, p, p, topColor, n, p, p, topColor);
		quad(pose, buf, n, n, n, sideColor, n, n, p, sideColor, n, p, p, topColor, n, p, n, topColor);
		quad(pose, buf, p, n, n, sideColor, p, p, n, topColor, p, p, p, topColor, p, n, p, sideColor);
	}

	/**
	 * Draws a camera-facing ribbon segment between two points with soft fade from core to edges.
	 */
	public static void cameraRibbonSegment(PoseStack.Pose pose, VertexConsumer buf,
			float ax, float ay, float az, float bx, float by, float bz,
			float halfWidthA, float halfWidthB, int colorA, int colorB, float glowMul) {
		float dx = bx - ax, dy = by - ay, dz = bz - az;
		// Midpoint is already camera-relative, so view vector from camera to midpoint is (mx, my, mz)
		float mx = (ax + bx) * 0.5f, my = (ay + by) * 0.5f, mz = (az + bz) * 0.5f;
		// Side vector = normalize(dir x view)
		float sx = dy * mz - dz * my;
		float sy = dz * mx - dx * mz;
		float sz = dx * my - dy * mx;
		float lenSq = sx * sx + sy * sy + sz * sz;
		if (lenSq < 1.0E-8f) {
			sx = 1f;
			sy = 0f;
			sz = 0f;
		} else {
			float inv = 1f / Mth.sqrt(lenSq);
			sx *= inv;
			sy *= inv;
			sz *= inv;
		}

		// Core quad
		quad(pose, buf,
				ax - sx * halfWidthA, ay - sy * halfWidthA, az - sz * halfWidthA, colorA,
				bx - sx * halfWidthB, by - sy * halfWidthB, bz - sz * halfWidthB, colorB,
				bx + sx * halfWidthB, by + sy * halfWidthB, bz + sz * halfWidthB, colorB,
				ax + sx * halfWidthA, ay + sy * halfWidthA, az + sz * halfWidthA, colorA);

		// Soft outer glow skirts
		if (glowMul > 1.01f) {
			float ga = halfWidthA * glowMul;
			float gb = halfWidthB * glowMul;
			int za = WorldGeometry.withAlpha(colorA, 0f);
			int zb = WorldGeometry.withAlpha(colorB, 0f);
			int ea = WorldGeometry.withAlpha(colorA, 0.5f);
			int eb = WorldGeometry.withAlpha(colorB, 0.5f);
			quad(pose, buf,
					ax - sx * ga, ay - sy * ga, az - sz * ga, za,
					bx - sx * gb, by - sy * gb, bz - sz * gb, zb,
					bx - sx * halfWidthB, by - sy * halfWidthB, bz - sz * halfWidthB, eb,
					ax - sx * halfWidthA, ay - sy * halfWidthA, az - sz * halfWidthA, ea);
			quad(pose, buf,
					ax + sx * halfWidthA, ay + sy * halfWidthA, az + sz * halfWidthA, ea,
					bx + sx * halfWidthB, by + sy * halfWidthB, bz + sz * halfWidthB, eb,
					bx + sx * gb, by + sy * gb, bz + sz * gb, zb,
					ax + sx * ga, ay + sy * ga, az + sz * ga, za);
		}
	}

	// ---- Pure-Java 3D world-space bitmap text helpers (for DamagePopups and unit tests) ----

	/** Returns the 5-row bitmap mask for a supported character ({@code 0-9}, {@code +}, {@code -}, {@code .}), or null. */
	public static int[] glyphRows(char ch) {
		if (ch >= '0' && ch <= '9') {
			return DIGITS[ch - '0'];
		}
		return switch (ch) {
			case '-' -> GLYPH_MINUS;
			case '+' -> GLYPH_PLUS;
			case '.' -> GLYPH_DOT;
			default -> null;
		};
	}

	/** Width in pixel columns of a single character glyph. */
	public static int glyphColumns(char ch) {
		if (ch == '.') {
			return 1;
		}
		return glyphRows(ch) != null ? 3 : 0;
	}

	/** Total pixel-column width of a rendered string (1-column spacing between characters). */
	public static int measureTextColumns(String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		int total = 0;
		int validChars = 0;
		for (int i = 0; i < text.length(); i++) {
			int w = glyphColumns(text.charAt(i));
			if (w > 0) {
				if (validChars > 0) {
					total += 1;
				}
				total += w;
				validChars++;
			}
		}
		return total;
	}

	/** Counts how many lit pixel quads will be emitted for {@code text} (useful for verification &amp; tests). */
	public static int countTextQuads(String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		int count = 0;
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			int[] rows = glyphRows(ch);
			if (rows == null) {
				continue;
			}
			int cols = glyphColumns(ch);
			for (int r = 0; r < 5; r++) {
				int mask = rows[r];
				if (cols == 1) {
					if ((mask & 0b010) != 0) {
						count++;
					}
				} else {
					for (int c = 0; c < 3; c++) {
						if (((mask >> (2 - c)) & 1) != 0) {
							count++;
						}
					}
				}
			}
		}
		return count;
	}

	/**
	 * Renders crisp billboarded 3D pixel-quad digits (e.g. {@code "-7"}, {@code "+4.5"}) centered at {@code (cx, cy, cz)}
	 * facing the camera, with a subtle dark drop shadow behind for contrast over bright skies.
	 */
	public static void drawBillboardText(PoseStack.Pose pose, VertexConsumer buf,
			String text, float cx, float cy, float cz,
			Vector3f right, Vector3f up, Vector3f forward,
			float pixelSize, int color, float alpha) {
		int totalCols = measureTextColumns(text);
		if (totalCols <= 0 || alpha <= 0.003f || pixelSize <= 0f) {
			return;
		}
		float startX = -totalCols * 0.5f * pixelSize;
		float startY = 2.5f * pixelSize; // top of 5-row grid

		int shadowColor = WorldGeometry.withAlpha(0xFF0A0A12, alpha * 0.65f);
		int fgTop = WorldGeometry.withAlpha(brighten(color, 0.25f), alpha);
		int fgBot = WorldGeometry.withAlpha(color, alpha);

		float shadowOffRight = pixelSize * 0.22f;
		float shadowOffUp = -pixelSize * 0.22f;
		float shadowOffFwd = 0.004f; // slightly further away along camera forward

		// Pass 1: drop shadow behind
		emitTextPass(pose, buf, text,
				cx + right.x * shadowOffRight + up.x * shadowOffUp + forward.x * shadowOffFwd,
				cy + right.y * shadowOffRight + up.y * shadowOffUp + forward.y * shadowOffFwd,
				cz + right.z * shadowOffRight + up.z * shadowOffUp + forward.z * shadowOffFwd,
				right, up, startX, startY, pixelSize, shadowColor, shadowColor);

		// Pass 2: crisp glowing foreground digits
		emitTextPass(pose, buf, text, cx, cy, cz, right, up, startX, startY, pixelSize, fgTop, fgBot);
	}

	private static void emitTextPass(PoseStack.Pose pose, VertexConsumer buf, String text,
			float cx, float cy, float cz, Vector3f right, Vector3f up,
			float startX, float startY, float px, int topColor, int botColor) {
		float cursor = startX;
		boolean first = true;
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			int[] rows = glyphRows(ch);
			int cols = glyphColumns(ch);
			if (rows == null || cols == 0) {
				continue;
			}
			if (!first) {
				cursor += px;
			}
			first = false;
			for (int r = 0; r < 5; r++) {
				int mask = rows[r];
				float yTop = startY - r * px;
				float yBot = yTop - px;
				int rowTop = WorldGeometry.lerpColor(topColor, botColor, r / 5f);
				int rowBot = WorldGeometry.lerpColor(topColor, botColor, (r + 1) / 5f);
				for (int c = 0; c < cols; c++) {
					boolean lit = cols == 1 ? (mask & 0b010) != 0 : ((mask >> (2 - c)) & 1) != 0;
					if (!lit) {
						continue;
					}
					float x0 = cursor + c * px;
					float x1 = x0 + px;
					float ax = cx + right.x * x0 + up.x * yBot;
					float ay = cy + right.y * x0 + up.y * yBot;
					float az = cz + right.z * x0 + up.z * yBot;

					float bx = cx + right.x * x1 + up.x * yBot;
					float by = cy + right.y * x1 + up.y * yBot;
					float bz = cz + right.z * x1 + up.z * yBot;

					float gx = cx + right.x * x1 + up.x * yTop;
					float gy = cy + right.y * x1 + up.y * yTop;
					float gz = cz + right.z * x1 + up.z * yTop;

					float dx = cx + right.x * x0 + up.x * yTop;
					float dy = cy + right.y * x0 + up.y * yTop;
					float dz = cz + right.z * x0 + up.z * yTop;

					quad(pose, buf, ax, ay, az, rowBot, bx, by, bz, rowBot, gx, gy, gz, rowTop, dx, dy, dz, rowTop);
				}
			}
			cursor += cols * px;
		}
	}
}
