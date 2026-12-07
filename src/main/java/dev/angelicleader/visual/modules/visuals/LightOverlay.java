package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders subtle glowing floor crosses or tiles on nearby solid spawnable blocks where light allows
 * hostile mob spawning (red for block light 0 always-spawn, yellow for night-spawn).
 */
public class LightOverlay extends Module {
	public enum SpawnState {
		SAFE,
		NIGHT,
		ALWAYS
	}

	private record SpawnSpot(int x, int y, int z, SpawnState state) {
	}

	public final NumberSetting range = add(new NumberSetting("Range", 12, 4, 24, 1));
	public final NumberSetting verticalRange = add(new NumberSetting("Vertical Range", 6, 2, 12, 1));
	public final NumberSetting scanInterval = add(new NumberSetting("Scan Interval", 4, 1, 20, 1, "t"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 65, 15, 100, 5, "%"));
	public final NumberSetting yOffset = add(new NumberSetting("Height Offset", 0.025, 0.005, 0.10, 0.005));
	public final BoolSetting showNightSpawns = add(new BoolSetting("Show Night Spawns", true));
	public final BoolSetting distanceFade = add(new BoolSetting("Distance Fade", true));
	public final BoolSetting pulseAlways = add(new BoolSetting("Pulse Danger", false));
	public final ModeSetting style = add(new ModeSetting("Style", "Cross", "Cross", "Tile", "Both"));
	public final NumberSetting crossThickness = add(new NumberSetting("Cross Width", 0.045, 0.02, 0.10, 0.005).visibleWhen(() -> style.is("Cross") || style.is("Both")));
	public final NumberSetting tileSize = add(new NumberSetting("Tile Size", 0.40, 0.20, 0.48, 0.02).visibleWhen(() -> style.is("Tile") || style.is("Both")));
	public final ColorSetting alwaysColor = add(new ColorSetting("Always Spawn", 0xFFFF4D5E));
	public final ColorSetting nightColor = add(new ColorSetting("Night Spawn", 0xFFFFC84D).visibleWhen(() -> showNightSpawns.isEnabled()));

	private final List<SpawnSpot> spots = new ArrayList<>();
	private int tickCounter;

	public LightOverlay() {
		super("Spawn Overlay", "Highlights blocks where hostile mobs can spawn", Category.VISUALS);
	}

	/**
	 * Pure-Java hostile spawn light classifier (MC 1.18+ / 26.3 rule):
	 * block light > 0 is always safe; block light 0 with sky light 0 is always-spawnable (red);
	 * block light 0 with sky light > 0 is night-spawnable (yellow) when enabled.
	 */
	public static SpawnState classifyLight(int blockLight, int skyLight, boolean includeNight) {
		if (blockLight > 0) {
			return SpawnState.SAFE;
		}
		if (skyLight <= 0) {
			return SpawnState.ALWAYS;
		}
		return includeNight ? SpawnState.NIGHT : SpawnState.SAFE;
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			spots.clear();
			return;
		}
		int interval = Math.max(1, scanInterval.intValue());
		if (tickCounter++ % interval != 0 && !spots.isEmpty()) {
			return;
		}
		rescan(p, level);
	}

	private void rescan(LocalPlayer player, ClientLevel level) {
		spots.clear();
		int r = range.intValue();
		int vr = verticalRange.intValue();
		boolean night = showNightSpawns.isEnabled();
		BlockPos origin = player.blockPosition();
		int rSq = r * r;
		int minY = Math.max(level.getMinY() + 1, origin.getY() - vr);
		int maxY = Math.min(level.getMaxY() - 2, origin.getY() + vr);

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();

		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (dx * dx + dz * dz > rSq) {
					continue;
				}
				int bx = origin.getX() + dx;
				int bz = origin.getZ() + dz;
				if (!level.hasChunk(bx >> 4, bz >> 4)) {
					continue;
				}
				for (int by = minY; by <= maxY; by++) {
					below.set(bx, by - 1, bz);
					BlockState belowState = level.getBlockState(below);
					if (!belowState.isValidSpawn(level, below, EntityTypes.ZOMBIE)) {
						continue;
					}
					pos.set(bx, by, bz);
					BlockState curState = level.getBlockState(pos);
					FluidState curFluid = level.getFluidState(pos);
					if (!NaturalSpawner.isValidEmptySpawnBlock(level, pos, curState, curFluid, EntityTypes.ZOMBIE)) {
						continue;
					}
					above.set(bx, by + 1, bz);
					BlockState aboveState = level.getBlockState(above);
					FluidState aboveFluid = level.getFluidState(above);
					if (!NaturalSpawner.isValidEmptySpawnBlock(level, above, aboveState, aboveFluid, EntityTypes.ZOMBIE)) {
						continue;
					}

					int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
					int skyLight = level.getBrightness(LightLayer.SKY, pos);
					SpawnState state = classifyLight(blockLight, skyLight, night);
					if (state != SpawnState.SAFE) {
						spots.add(new SpawnSpot(bx, by, bz, state));
					}
				}
			}
		}
	}

	@Override
	protected void onDisable() {
		spots.clear();
		tickCounter = 0;
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || spots.isEmpty()) {
			return;
		}
		List<SpawnSpot> snapshot = List.copyOf(spots);
		Vec3 cam = camera.pos;
		float maxR = range.floatValue();
		float baseAlpha = opacity.floatValue() / 100f;
		float elev = yOffset.floatValue();
		boolean doFade = distanceFade.isEnabled();
		boolean doPulse = pulseAlways.isEnabled();
		float pulseMul = doPulse
				? (0.68f + 0.32f * (float) Math.sin((System.currentTimeMillis() % 10_000L) / 1000.0 * 6.0))
				: 1.0f;
		int colAlways = alwaysColor.argb() | 0xFF000000;
		int colNight = nightColor.argb() | 0xFF000000;
		boolean drawTile = style.is("Tile") || style.is("Both");
		boolean drawCross = style.is("Cross") || style.is("Both");
		float halfThick = crossThickness.floatValue();
		float pad = tileSize.floatValue();

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (SpawnSpot s : snapshot) {
				float cx = (float) (s.x() + 0.5 - cam.x);
				float cy = (float) (s.y() + elev - cam.y);
				float cz = (float) (s.z() + 0.5 - cam.z);

				float dist = (float) Math.hypot(cx, cz);
				float fade = doFade
						? (1f - Math.max(0f, (dist - maxR * 0.72f) / Math.max(1f, maxR * 0.28f)))
						: 1.0f;
				if (fade <= 0.03f) {
					continue;
				}
				boolean always = s.state() == SpawnState.ALWAYS;
				int base = always ? colAlways : colNight;
				float a = baseAlpha * fade * (always ? pulseMul : 1.0f);

				if (drawTile) {
					int tileCol = WorldGeometry.withAlpha(base, a * (drawCross ? 0.35f : 0.55f));
					FxGeometry.quad(pose, buf,
							cx - pad, cy, cz - pad,
							cx - pad, cy, cz + pad,
							cx + pad, cy, cz + pad,
							cx + pad, cy, cz - pad,
							tileCol);
				}
				if (drawCross) {
					float arm = 0.33f;
					int crossCol = WorldGeometry.withAlpha(base, a);
					float cyUp = cy + 0.004f;
					// Diagonal 1: (-arm, -arm) -> (+arm, +arm)
					FxGeometry.quad(pose, buf,
							cx - arm - halfThick, cyUp, cz - arm + halfThick,
							cx - arm + halfThick, cyUp, cz - arm - halfThick,
							cx + arm + halfThick, cyUp, cz + arm - halfThick,
							cx + arm - halfThick, cyUp, cz + arm + halfThick,
							crossCol);
					// Diagonal 2: (-arm, +arm) -> (+arm, -arm)
					FxGeometry.quad(pose, buf,
							cx - arm + halfThick, cyUp, cz + arm + halfThick,
							cx - arm - halfThick, cyUp, cz + arm - halfThick,
							cx + arm - halfThick, cyUp, cz - arm - halfThick,
							cx + arm + halfThick, cyUp, cz - arm + halfThick,
							crossCol);
				}
			}
		});
	}
}
