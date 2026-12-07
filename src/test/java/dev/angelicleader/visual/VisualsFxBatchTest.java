package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.visuals.Breadcrumbs;
import dev.angelicleader.visual.modules.visuals.BreakHighlight;
import dev.angelicleader.visual.modules.visuals.ChunkBorders;
import dev.angelicleader.visual.modules.visuals.EnergyCape;
import dev.angelicleader.visual.modules.visuals.FireAura;
import dev.angelicleader.visual.modules.visuals.ItemGlow;
import dev.angelicleader.visual.modules.visuals.LightOverlay;
import dev.angelicleader.visual.modules.visuals.OrbitGems;
import dev.angelicleader.visual.modules.visuals.SwingArc;
import dev.angelicleader.visual.modules.visuals.VisualsFxBatch;
import dev.angelicleader.visual.modules.visuals.Waypoints;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-Java unit tests for all 10 Visuals FX batch modules, math helpers, persistence, and config roundtrip. */
class VisualsFxBatchTest {

	@Test
	void registersAllTenModulesDisabledInVisualsCategory() {
		ModuleManager mm = new ModuleManager();
		VisualsFxBatch.registerAll(mm);

		assertEquals(10, mm.getModules().size());
		List<String> expectedNames = List.of(
				"Breadcrumbs", "Swing Arc", "Fire Aura", "Energy Cape", "Break Highlight",
				"Waypoints", "Chunk Grid", "Spawn Overlay", "Item Glow", "Orbit Gems");
		for (String name : expectedNames) {
			Module m = mm.get(name);
			assertNotNull(m, "Missing registered module: " + name);
			assertEquals(Category.VISUALS, m.getCategory(), "Module must be in Category.VISUALS: " + name);
			assertFalse(m.isEnabled(), "Module must default to disabled: " + name);
			assertFalse(m.getSettings().isEmpty(), "Module should expose settings: " + name);
		}
	}

	@Test
	void settingsAndConfigRoundtripAllTenModules(@TempDir Path tmp) throws Exception {
		ModuleManager mm1 = new ModuleManager();
		VisualsFxBatch.registerAll(mm1);

		Breadcrumbs bc = mm1.get(Breadcrumbs.class);
		bc.setEnabled(true);
		bc.maxDistance.set(240.0);
		bc.colorMode.set("Rainbow");
		bc.showNodes.set(false);

		EnergyCape cape = mm1.get(EnergyCape.class);
		cape.length.set(1.5);
		cape.useAccent.set(false);
		cape.topColor.set(0xFF112233);

		OrbitGems gems = mm1.get(OrbitGems.class);
		gems.count.set(8.0);
		gems.radius.set(1.4);
		gems.firstPerson.set(true);

		ItemGlow glow = mm1.get(ItemGlow.class);
		glow.colorMode.set("Accent");
		glow.groundedOnly.set(true);

		ChunkBorders grid = mm1.get(ChunkBorders.class);
		grid.radius.set(2.0);
		grid.height.set(48.0);

		LightOverlay overlay = mm1.get(LightOverlay.class);
		overlay.showNightSpawns.set(false);
		overlay.style.set("Both");

		Path cfgPath = tmp.resolve("fx_config.json");
		ConfigManager saveCfg = new ConfigManager(mm1, cfgPath);
		JsonObject snapshot = saveCfg.toJson();
		saveCfg.save();

		ModuleManager mm2 = new ModuleManager();
		VisualsFxBatch.registerAll(mm2);
		ConfigManager loadCfg = new ConfigManager(mm2, cfgPath);
		assertTrue(loadCfg.load());
		assertEquals(0, loadCfg.fromJson(snapshot));

		assertTrue(mm2.get(Breadcrumbs.class).isEnabled());
		assertEquals(240.0, mm2.get(Breadcrumbs.class).maxDistance.get(), 1e-6);
		assertEquals("Rainbow", mm2.get(Breadcrumbs.class).colorMode.get());
		assertFalse(mm2.get(Breadcrumbs.class).showNodes.isEnabled());

		assertEquals(1.5, mm2.get(EnergyCape.class).length.get(), 1e-6);
		assertFalse(mm2.get(EnergyCape.class).useAccent.isEnabled());
		assertEquals(0xFF112233, mm2.get(EnergyCape.class).topColor.argb());

		assertEquals(8, mm2.get(OrbitGems.class).count.intValue());
		assertEquals(1.4, mm2.get(OrbitGems.class).radius.get(), 1e-6);
		assertTrue(mm2.get(OrbitGems.class).firstPerson.isEnabled());

		assertEquals("Accent", mm2.get(ItemGlow.class).colorMode.get());
		assertTrue(mm2.get(ItemGlow.class).groundedOnly.isEnabled());

		assertEquals(2, mm2.get(ChunkBorders.class).radius.intValue());
		assertEquals(48, mm2.get(ChunkBorders.class).height.intValue());

		assertFalse(mm2.get(LightOverlay.class).showNightSpawns.isEnabled());
		assertEquals("Both", mm2.get(LightOverlay.class).style.get());
	}

	@Test
	void breadcrumbsSpacingAndDistancePruning() {
		Deque<Vec3> pts = new ArrayDeque<>();
		assertTrue(Breadcrumbs.appendAndPrune(pts, new Vec3(0, 64, 0), 1.0, 5.0, 100));
		// Too close to previous point -> ignored
		assertFalse(Breadcrumbs.appendAndPrune(pts, new Vec3(0.4, 64, 0), 1.0, 5.0, 100));
		assertEquals(1, pts.size());

		// Walk 10 blocks in 1-block steps with maxDistance=5.0
		for (int x = 1; x <= 10; x++) {
			assertTrue(Breadcrumbs.appendAndPrune(pts, new Vec3(x, 64, 0), 1.0, 5.0, 100));
		}
		double length = Breadcrumbs.totalPathLength(pts);
		assertTrue(length <= 5.0001, "Expected pruned path length <= 5.0, got " + length);
		assertEquals(10.0, pts.peekLast().x, 1e-6);
		assertEquals(5.0, pts.peekFirst().x, 1e-6);

		// Point count cap
		assertTrue(Breadcrumbs.appendAndPrune(pts, new Vec3(11, 64, 0), 1.0, 50.0, 3));
		assertEquals(3, pts.size());
	}

	@Test
	void capeWaveMathRespondsToSpeedFallAndPinnedShoulders() {
		// Shoulder row (rowT = 0) stays anchored at (0, 0)
		float[] shoulder = EnergyCape.computeCapeOffset(0f, 0f, 0.3, -0.4, 2.0f, 1.2f);
		assertEquals(0f, shoulder[0], 1e-6f);
		assertEquals(0f, shoulder[1], 1e-6f);

		// Faster horizontal speed lifts the cape further backward and less steeply downward
		float[] idleHem = EnergyCape.computeCapeOffset(1f, 0f, 0.0, 0.0, 0f, 1.2f);
		float[] sprintHem = EnergyCape.computeCapeOffset(1f, 0f, 0.30, 0.0, 0f, 1.2f);
		assertTrue(sprintHem[0] > idleHem[0] + 0.3f, "Sprinting should lift cape backward");
		assertTrue(sprintHem[1] < idleHem[1], "Sprinting should raise hem vertically");

		// Falling adds updraft lift compared to standing still
		float[] fallingHem = EnergyCape.computeCapeOffset(1f, 0f, 0.0, -0.45, 0f, 1.2f);
		assertTrue(fallingHem[0] > idleHem[0] + 0.25f, "Falling should billow cape upward/backward");
	}

	@Test
	void waypointStorageNearestSearchAndJsonRoundtrip(@TempDir Path tmp) throws Exception {
		Waypoints wp = new Waypoints();
		wp.addWaypoint(new Waypoints.Waypoint("Base", 10, 64, 20, "minecraft:overworld", 0xFFB48CFF));
		wp.addWaypoint(new Waypoints.Waypoint("Farm", 100, 70, -40, "minecraft:overworld", 0xFF5AC8FA));
		wp.addWaypoint(new Waypoints.Waypoint("Portal", 12, 64, 20, "minecraft:the_nether", 0xFFFF4D5E));

		assertEquals(2, wp.waypointsForDimension("minecraft:overworld").size());
		assertEquals(1, wp.waypointsForDimension("minecraft:the_nether").size());

		Path file = tmp.resolve("waypoints.json");
		wp.saveTo(file);

		Waypoints loaded = new Waypoints();
		assertTrue(loaded.loadFrom(file));
		assertEquals(3, loaded.getAllWaypoints().size());

		// Nearest in overworld around (95, 70, -35) must be "Farm", NOT "Portal" in Nether
		Waypoints.Waypoint removed = loaded.removeNearest(95, 70, -35, "minecraft:overworld", 50.0);
		assertNotNull(removed);
		assertEquals("Farm", removed.name());
		assertEquals(1, loaded.waypointsForDimension("minecraft:overworld").size());

		// Range limit respected
		assertNull(loaded.removeNearest(500, 64, 500, "minecraft:overworld", 10.0));
		// Dimension isolation respected
		assertNull(loaded.removeNearest(10, 64, 20, "minecraft:the_end", 100.0));
	}

	@Test
	void chunkBorderCoordinatesHandleNegativeAndPositiveChunks() {
		assertEquals(0, ChunkBorders.chunkOrigin(0));
		assertEquals(0, ChunkBorders.chunkOrigin(15));
		assertEquals(16, ChunkBorders.chunkOrigin(16));
		assertEquals(-16, ChunkBorders.chunkOrigin(-1));
		assertEquals(-16, ChunkBorders.chunkOrigin(-16));
		assertEquals(-32, ChunkBorders.chunkOrigin(-17));

		// Radius 1: 4 primary corners around chunk (2, -1) -> x in {32, 48}, z in {-16, 0}
		List<int[]> r1 = ChunkBorders.gridCornerPillars(2, -1, 1);
		assertEquals(4, r1.size());
		assertTrue(r1.stream().allMatch(p -> p[2] == 1));
		int[] b1 = ChunkBorders.gridBounds(2, -1, 1);
		assertEquals(32, b1[0]);
		assertEquals(48, b1[1]);
		assertEquals(-16, b1[2]);
		assertEquals(0, b1[3]);

		// Radius 2: 3x3 chunks -> 4x4 = 16 corner pillars, 4 of which are primary current chunk corners
		List<int[]> r2 = ChunkBorders.gridCornerPillars(0, 0, 2);
		assertEquals(16, r2.size());
		assertEquals(4, r2.stream().filter(p -> p[2] == 1).count());
		int[] b2 = ChunkBorders.gridBounds(0, 0, 2);
		assertEquals(-16, b2[0]);
		assertEquals(32, b2[1]);
	}

	@Test
	void itemGlowRarityColorsAreDistinctAndOpaque() {
		int common = ItemGlow.colorForRarity(Rarity.COMMON);
		int uncommon = ItemGlow.colorForRarity(Rarity.UNCOMMON);
		int rare = ItemGlow.colorForRarity(Rarity.RARE);
		int epic = ItemGlow.colorForRarity(Rarity.EPIC);

		assertEquals(common, ItemGlow.colorForRarity(null));
		assertEquals(0xFF, common >>> 24);
		assertEquals(0xFF, uncommon >>> 24);
		assertEquals(0xFF, rare >>> 24);
		assertEquals(0xFF, epic >>> 24);
		assertNotEquals(common, uncommon);
		assertNotEquals(uncommon, rare);
		assertNotEquals(rare, epic);
		assertNotEquals(common, epic);
	}

	@Test
	void orbitGemMathMaintainsRadiusAndSymmetry() {
		int count = 4;
		double r = 1.25;
		double baseH = 1.0;
		for (int i = 0; i < count; i++) {
			double[] p = OrbitGems.gemOffset(i, count, r, 0.0, 1.0, baseH);
			assertEquals(r, Math.hypot(p[0], p[2]), 1e-6);
		}
		// Opposite gems at t=0 sit directly across origin in XZ
		double[] g0 = OrbitGems.gemOffset(0, count, r, 0.0, 1.0, baseH);
		double[] g2 = OrbitGems.gemOffset(2, count, r, 0.0, 1.0, baseH);
		assertEquals(-g0[0], g2[0], 1e-6);
		assertEquals(-g0[2], g2[2], 1e-6);
	}

	@Test
	void swingArcFireAuraBreakHighlightAndLightOverlayMath() {
		// SwingArc crescent tapers to 0 at endpoints and peaks in the interior
		assertEquals(0f, SwingArc.crescentProfile(0f), 1e-5f);
		assertEquals(0f, SwingArc.crescentProfile(1f), 1e-5f);
		assertTrue(SwingArc.crescentProfile(0.6f) > 0.7f);
		float[] win = SwingArc.sweepWindow(0.5f);
		assertTrue(win[1] > win[0]);

		// FireAura double helix strands are opposite each other in XZ
		float[] s0 = FireAura.helixPoint(0.5f, 0, 0.8f, 2.0f, 0.4f);
		float[] s1 = FireAura.helixPoint(0.5f, 1, 0.8f, 2.0f, 0.4f);
		assertEquals(s0[1], s1[1], 1e-5f);
		assertEquals(-s0[0], s1[0], 1e-5f);
		assertEquals(-s0[2], s1[2], 1e-5f);

		// BreakHighlight expand/shrink/rise & stage sync
		AABB unit = new AABB(0, 0, 0, 1, 1, 1);
		AABB expLow = BreakHighlight.animatedBox(unit, 0.0f, "Expand");
		AABB expFull = BreakHighlight.animatedBox(unit, 1.0f, "Expand");
		assertTrue(expFull.getXsize() > expLow.getXsize());
		AABB shrinkFull = BreakHighlight.animatedBox(unit, 1.0f, "Shrink");
		assertTrue(shrinkFull.getXsize() < 0.25);
		AABB riseHalf = BreakHighlight.animatedBox(unit, 0.5f, "Rise");
		assertTrue(riseHalf.maxY > 0.5 && riseHalf.maxY < 1.0);
		assertTrue(BreakHighlight.advanceProgress(0.1f, 0.05f, 4) >= 0.4f);

		// LightOverlay hostile mob spawn classification
		assertEquals(LightOverlay.SpawnState.ALWAYS, LightOverlay.classifyLight(0, 0, true));
		assertEquals(LightOverlay.SpawnState.ALWAYS, LightOverlay.classifyLight(0, 0, false));
		assertEquals(LightOverlay.SpawnState.NIGHT, LightOverlay.classifyLight(0, 15, true));
		assertEquals(LightOverlay.SpawnState.SAFE, LightOverlay.classifyLight(0, 15, false));
		assertEquals(LightOverlay.SpawnState.SAFE, LightOverlay.classifyLight(1, 0, true));
	}
}
