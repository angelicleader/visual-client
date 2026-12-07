package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean customizable Pulse-style 3D glowing chunk boundary grid around the player with
 * emphasized corner pillars and horizontal layer bands.
 */
public class ChunkBorders extends Module {
	public final NumberSetting radius = add(new NumberSetting("Chunk Radius", 1, 1, 2, 1));
	public final NumberSetting height = add(new NumberSetting("Grid Height", 32, 8, 96, 4));
	public final BoolSetting showHorizontalBands = add(new BoolSetting("Layer Bands", true));
	public final NumberSetting bandSpacing = add(new NumberSetting("Layer Spacing", 4, 2, 16, 2).visibleWhen(() -> showHorizontalBands.isEnabled()));
	public final BoolSetting highlightSections = add(new BoolSetting("16-Block Sections", true).visibleWhen(() -> showHorizontalBands.isEnabled()));
	public final NumberSetting lineWidth = add(new NumberSetting("Line Width", 0.035, 0.015, 0.09, 0.005));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 65, 10, 100, 5, "%"));
	public final BoolSetting subGrid = add(new BoolSetting("Sub-Chunk Lines", true));
	public final NumberSetting subStep = add(new NumberSetting("Sub-Grid Step", 4, 2, 8, 2).visibleWhen(() -> subGrid.isEnabled()));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting color = add(new ColorSetting("Grid Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting cornerColor = add(new ColorSetting("Corner Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));

	public ChunkBorders() {
		super("Chunk Grid", "Customizable glowing 3D chunk boundary grid", Category.VISUALS);
	}

	/** Pure-Java chunk minimum world coordinate for a given block coordinate. */
	public static int chunkOrigin(int blockCoord) {
		return Math.floorDiv(blockCoord, 16) * 16;
	}

	/**
	 * Pure-Java list of world-space chunk boundary corner coordinates {@code {x, z, isCurrentChunkCorner}}
	 * spanning chunks {@code [centerChunkX - radius .. centerChunkX + radius]} (inclusive).
	 */
	public static List<int[]> gridCornerPillars(int centerChunkX, int centerChunkZ, int chunkRadius) {
		int r = Math.max(1, Math.min(2, chunkRadius));
		// Radius 1: 1x1 current chunk [cx..cx+1] x [cz..cz+1] (4 corners)
		// Radius 2: 3x3 chunk neighborhood [cx-1..cx+2] x [cz-1..cz+2] (16 corners)
		int minCx = r == 1 ? centerChunkX : centerChunkX - 1;
		int maxCx = r == 1 ? centerChunkX + 1 : centerChunkX + 2;
		int minCz = r == 1 ? centerChunkZ : centerChunkZ - 1;
		int maxCz = r == 1 ? centerChunkZ + 1 : centerChunkZ + 2;
		List<int[]> out = new ArrayList<>();
		for (int gx = minCx; gx <= maxCx; gx++) {
			for (int gz = minCz; gz <= maxCz; gz++) {
				boolean isCurrentCorner = (gx == centerChunkX || gx == centerChunkX + 1)
						&& (gz == centerChunkZ || gz == centerChunkZ + 1);
				out.add(new int[]{gx * 16, gz * 16, isCurrentCorner ? 1 : 0});
			}
		}
		return out;
	}

	/** Computes world coordinate span {@code {minX, maxX, minZ, maxZ}} for the visible chunk grid. */
	public static int[] gridBounds(int centerChunkX, int centerChunkZ, int chunkRadius) {
		int r = Math.max(1, Math.min(2, chunkRadius));
		if (r == 1) {
			return new int[]{
					centerChunkX * 16, (centerChunkX + 1) * 16,
					centerChunkZ * 16, (centerChunkZ + 1) * 16
			};
		}
		return new int[]{
				(centerChunkX - 1) * 16, (centerChunkX + 2) * 16,
				(centerChunkZ - 1) * 16, (centerChunkZ + 2) * 16
		};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			return;
		}
		ChunkPos cp = p.chunkPosition();
		int cx = cp.x();
		int cz = cp.z();
		int r = radius.intValue();
		int h = height.intValue();
		boolean drawBands = showHorizontalBands.isEnabled();
		int spacing = bandSpacing.intValue();
		boolean markSections = highlightSections.isEnabled();
		float halfW = lineWidth.floatValue() * 0.5f;
		float alpha = opacity.floatValue() / 100f;
		boolean drawSub = subGrid.isEnabled();
		int subInterval = Math.max(2, subStep.intValue());

		int baseCol;
		int cornerCol;
		if (rainbow.isEnabled()) {
			float hue = (float) (((System.currentTimeMillis() / 1000.0) * 0.18 * rainbowSpeed.get()) % 1.0);
			baseCol = FxGeometry.rainbow(hue);
			cornerCol = FxGeometry.rainbow(hue + 0.30f);
		} else {
			baseCol = FxGeometry.resolveColor(useAccent.isEnabled(), color.argb());
			cornerCol = cornerColor.argb() | 0xFF000000;
		}

		int playerY = (int) Math.floor(p.getY());
		int minY = Math.max(level.getMinY(), playerY - h / 2);
		int maxY = Math.min(level.getMaxY(), playerY + h / 2);
		if (maxY <= minY) {
			return;
		}

		int[] bounds = gridBounds(cx, cz, r);
		int minX = bounds[0], maxX = bounds[1], minZ = bounds[2], maxZ = bounds[3];
		List<int[]> pillars = gridCornerPillars(cx, cz, r);

		Vec3 cam = camera.pos;
		float camX = (float) cam.x;
		float camY = (float) cam.y;
		float camZ = (float) cam.z;
		float midY = (minY + maxY) * 0.5f;
		float halfSpanY = Math.max(1f, (maxY - minY) * 0.5f);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			// 1. Vertical chunk corner pillars (split at midY so top & bottom fade smoothly to transparent)
			for (int[] pillar : pillars) {
				float px = pillar[0] - camX;
				float pz = pillar[1] - camZ;
				boolean primary = pillar[2] == 1;
				int col = primary ? cornerCol : baseCol;
				float w = primary ? halfW * 1.45f : halfW * 0.95f;
				float aMid = primary ? alpha : alpha * 0.65f;

				int cMid = WorldGeometry.withAlpha(col, aMid);
				int cEnd = WorldGeometry.withAlpha(col, 0.0f);
				FxGeometry.beam(pose, buf, px, minY - camY, pz, px, midY - camY, pz, w, cEnd, cMid);
				FxGeometry.beam(pose, buf, px, midY - camY, pz, px, maxY - camY, pz, w, cMid, cEnd);
			}

			// 2. Subtle intermediate vertical sub-chunk dividers along the current chunk perimeter
			if (drawSub) {
				int curX0 = cx * 16, curX1 = (cx + 1) * 16;
				int curZ0 = cz * 16, curZ1 = (cz + 1) * 16;
				int cMid = WorldGeometry.withAlpha(baseCol, alpha * 0.35f);
				int cEnd = WorldGeometry.withAlpha(baseCol, 0.0f);
				float subW = halfW * 0.65f;
				for (int step = subInterval; step < 16; step += subInterval) {
					float sx = curX0 + step - camX;
					float sz = curZ0 + step - camZ;
					// North & South walls
					FxGeometry.beam(pose, buf, sx, minY - camY, curZ0 - camZ, sx, midY - camY, curZ0 - camZ, subW, cEnd, cMid);
					FxGeometry.beam(pose, buf, sx, midY - camY, curZ0 - camZ, sx, maxY - camY, curZ0 - camZ, subW, cMid, cEnd);
					FxGeometry.beam(pose, buf, sx, minY - camY, curZ1 - camZ, sx, midY - camY, curZ1 - camZ, subW, cEnd, cMid);
					FxGeometry.beam(pose, buf, sx, midY - camY, curZ1 - camZ, sx, maxY - camY, curZ1 - camZ, subW, cMid, cEnd);
					// West & East walls
					FxGeometry.beam(pose, buf, curX0 - camX, minY - camY, sz, curX0 - camX, midY - camY, sz, subW, cEnd, cMid);
					FxGeometry.beam(pose, buf, curX0 - camX, midY - camY, sz, curX0 - camX, maxY - camY, sz, subW, cMid, cEnd);
					FxGeometry.beam(pose, buf, curX1 - camX, minY - camY, sz, curX1 - camX, midY - camY, sz, subW, cEnd, cMid);
					FxGeometry.beam(pose, buf, curX1 - camX, midY - camY, sz, curX1 - camX, maxY - camY, sz, subW, cMid, cEnd);
				}
			}

			// 3. Optional horizontal layer bands every bandSpacing blocks (emphasized at every 16-block section boundary)
			if (drawBands) {
				int firstBandY = Math.floorDiv(minY + spacing - 1, spacing) * spacing;
				for (int by = firstBandY; by <= maxY; by += spacing) {
					float distNorm = Math.abs(by - midY) / halfSpanY;
					float yFade = Math.max(0f, 1f - distNorm * distNorm);
					if (yFade <= 0.02f) {
						continue;
					}
					boolean sectionBoundary = markSections && Math.floorMod(by, 16) == 0;
					float bandW = sectionBoundary ? halfW * 1.15f : halfW * 0.72f;
					int bandBaseCol = sectionBoundary ? WorldGeometry.lerpColor(baseCol, cornerCol, 0.5f) : baseCol;
					int bandCol = WorldGeometry.withAlpha(bandBaseCol, alpha * yFade * (sectionBoundary ? 0.9f : 0.55f));
					float ry = by - camY;

					// Lines parallel to X along each Z chunk border
					for (int gz = minZ; gz <= maxZ; gz += 16) {
						float rz = gz - camZ;
						FxGeometry.beam(pose, buf, minX - camX, ry, rz, maxX - camX, ry, rz, bandW, bandCol, bandCol);
					}
					// Lines parallel to Z along each X chunk border
					for (int gx = minX; gx <= maxX; gx += 16) {
						float rx = gx - camX;
						FxGeometry.beam(pose, buf, rx, ry, minZ - camZ, rx, ry, maxZ - camZ, bandW, bandCol, bandCol);
					}
				}
			}
		});
	}
}
