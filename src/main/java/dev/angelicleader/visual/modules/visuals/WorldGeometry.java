package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;

/** Small helpers that emit position-colour quads (vanilla debug_quads render type: translucent, no cull). */
final class WorldGeometry {
	private WorldGeometry() {
	}

	static void quad(PoseStack.Pose pose, VertexConsumer buf, float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd) {
		buf.addVertex(pose, a[0], a[1], a[2]).setColor(ca);
		buf.addVertex(pose, b[0], b[1], b[2]).setColor(cb);
		buf.addVertex(pose, c[0], c[1], c[2]).setColor(cc);
		buf.addVertex(pose, d[0], d[1], d[2]).setColor(cd);
	}

	static void box(PoseStack.Pose pose, VertexConsumer buf, AABB box, int color) {
		float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
		float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;
		face(pose, buf, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
		face(pose, buf, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, color);
		face(pose, buf, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, color);
		face(pose, buf, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
		face(pose, buf, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color);
		face(pose, buf, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, color);
	}

	private static void face(PoseStack.Pose pose, VertexConsumer buf, float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz, int color) {
		buf.addVertex(pose, ax, ay, az).setColor(color);
		buf.addVertex(pose, bx, by, bz).setColor(color);
		buf.addVertex(pose, cx, cy, cz).setColor(color);
		buf.addVertex(pose, dx, dy, dz).setColor(color);
	}

	static int lerpColor(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
	}

	static int withAlpha(int argb, float alphaMul) {
		int a = Math.round((argb >>> 24) * Math.max(0, Math.min(1, alphaMul)));
		return a << 24 | argb & 0xFFFFFF;
	}
}
