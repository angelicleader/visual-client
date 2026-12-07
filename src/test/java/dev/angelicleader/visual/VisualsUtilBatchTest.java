package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualsUtilBatch;
import dev.angelicleader.visual.modules.utilities.ArmorAlert;
import dev.angelicleader.visual.modules.utilities.ToggleSprint;
import dev.angelicleader.visual.modules.utilities.WindowTitle;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import dev.angelicleader.visual.modules.visuals.CustomFov;
import dev.angelicleader.visual.modules.visuals.DeathMarker;
import dev.angelicleader.visual.modules.visuals.HitMarker;
import dev.angelicleader.visual.modules.visuals.KillEffects;
import dev.angelicleader.visual.modules.visuals.LowShield;
import dev.angelicleader.visual.modules.visuals.ScreenEffects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-Java unit tests for the 10 Visual Tweaks & QoL Utility modules. */
class VisualsUtilBatchTest {

	@Test
	void registersAllTenModulesDisabledByDefault() {
		ModuleManager mm = new ModuleManager();
		VisualsUtilBatch.registerAll(mm);

		assertEquals(10, mm.getModules().size());
		assertEquals(7, mm.byCategory(Category.VISUALS).size());
		assertEquals(3, mm.byCategory(Category.UTILITIES).size());

		for (Module m : mm.getModules()) {
			assertFalse(m.isEnabled(), "Module must be disabled by default: " + m.getName());
		}

		assertNotNull(mm.get("Camera Tweaks"));
		assertNotNull(mm.get("Dynamic FOV"));
		assertNotNull(mm.get("Screen FX"));
		assertNotNull(mm.get("Hitmarker"));
		assertNotNull(mm.get("Kill Effects"));
		assertNotNull(mm.get("Death Marker"));
		assertNotNull(mm.get("Shield Tweaks"));
		assertNotNull(mm.get("Armor Alert"));
		assertNotNull(mm.get("Toggle Sprint"));
		assertNotNull(mm.get("Custom Title"));
	}

	@Test
	void configRoundtripPreservesAllSettings(@TempDir Path tempDir) {
		ModuleManager src = new ModuleManager();
		VisualsUtilBatch.registerAll(src);

		CameraTweaks ct = src.get(CameraTweaks.class);
		ct.distance.set(7.5);
		ct.noClip.set(true);
		ct.setEnabled(true);

		CustomFov fov = src.get(CustomFov.class);
		fov.scale.set(50.0);
		fov.sprintFov.set(false);
		fov.bowFov.set(false);

		ScreenEffects fx = src.get(ScreenEffects.class);
		fx.healthThreshold.set(10.0);
		fx.cinematicBars.set(true);
		fx.barHeight.set(14.0);

		HitMarker hm = src.get(HitMarker.class);
		hm.sound.set("Amethyst");
		hm.pitch.set(1.5);
		hm.duration.set(300.0);
		hm.setEnabled(true);

		KillEffects ke = src.get(KillEffects.class);
		ke.mode.set("Lightning");
		ke.scale.set(1.8);

		DeathMarker dm = src.get(DeathMarker.class);
		dm.beamWidth.set(0.6);
		dm.autoClear.set(false);

		LowShield ls = src.get(LowShield.class);
		ls.offsetY.set(-0.26);
		ls.scale.set(0.75);
		ls.onlyWhenBlocking.set(false);

		ArmorAlert aa = src.get(ArmorAlert.class);
		aa.threshold.set(30.0);
		aa.cooldown.set(25.0);
		aa.playSound.set(false);

		ToggleSprint ts = src.get(ToggleSprint.class);
		ts.toggleSneak.set(true);

		WindowTitle wt = src.get(WindowTitle.class);
		wt.customPrefix.set("Visual Client");
		wt.showFps.set(false);
		wt.setEnabled(true);

		ConfigManager saver = new ConfigManager(src, tempDir.resolve("config.json"));
		JsonObject json = saver.toJson();

		ModuleManager dst = new ModuleManager();
		VisualsUtilBatch.registerAll(dst);
		ConfigManager loader = new ConfigManager(dst, tempDir.resolve("config.json"));
		assertEquals(0, loader.fromJson(json));

		assertTrue(dst.get(CameraTweaks.class).isEnabled());
		assertEquals(7.5, dst.get(CameraTweaks.class).distance.get(), 1e-6);
		assertTrue(dst.get(CameraTweaks.class).noClip.isEnabled());

		assertEquals(50.0, dst.get(CustomFov.class).scale.get(), 1e-6);
		assertFalse(dst.get(CustomFov.class).sprintFov.isEnabled());
		assertFalse(dst.get(CustomFov.class).bowFov.isEnabled());

		assertEquals(10.0, dst.get(ScreenEffects.class).healthThreshold.get(), 1e-6);
		assertTrue(dst.get(ScreenEffects.class).cinematicBars.isEnabled());
		assertEquals(14.0, dst.get(ScreenEffects.class).barHeight.get(), 1e-6);

		assertTrue(dst.get(HitMarker.class).isEnabled());
		assertEquals("Amethyst", dst.get(HitMarker.class).sound.get());
		assertEquals(1.5, dst.get(HitMarker.class).pitch.get(), 1e-6);
		assertEquals(300, dst.get(HitMarker.class).duration.intValue());

		assertEquals("Lightning", dst.get(KillEffects.class).mode.get());
		assertEquals(1.8, dst.get(KillEffects.class).scale.get(), 1e-6);

		assertEquals(0.6, dst.get(DeathMarker.class).beamWidth.get(), 1e-6);
		assertFalse(dst.get(DeathMarker.class).autoClear.isEnabled());

		assertEquals(-0.26, dst.get(LowShield.class).offsetY.get(), 1e-6);
		assertEquals(0.75, dst.get(LowShield.class).scale.get(), 1e-6);
		assertFalse(dst.get(LowShield.class).onlyWhenBlocking.isEnabled());

		assertEquals(30, dst.get(ArmorAlert.class).threshold.intValue());
		assertEquals(25, dst.get(ArmorAlert.class).cooldown.intValue());
		assertFalse(dst.get(ArmorAlert.class).playSound.isEnabled());

		assertTrue(dst.get(ToggleSprint.class).toggleSneak.isEnabled());

		assertTrue(dst.get(WindowTitle.class).isEnabled());
		assertEquals("Visual Client", dst.get(WindowTitle.class).customPrefix.get());
		assertFalse(dst.get(WindowTitle.class).showFps.isEnabled());
	}

	@Test
	void fovScalingMathMatchesVanillaStaticAndAmplifiedModes() {
		// 0% scale => completely static 1.0f regardless of sprint, flying, or bow draw
		assertEquals(1.0f, CustomFov.computeModifier(true, true, 1.5f, true, true, 20, 1.0f, 0f), 1e-5f);

		// 100% scale, sprinting (speedRatio = 1.3) => (1.3 + 1) / 2 = 1.15f
		assertEquals(1.15f, CustomFov.computeModifier(false, true, 1.3f, false, true, 0, 1.0f, 100f), 1e-5f);

		// 150% scale amplifies deviation (0.15 * 1.5 = 0.225 => 1.225f)
		assertEquals(1.225f, CustomFov.computeModifier(false, true, 1.3f, false, true, 0, 1.0f, 150f), 1e-5f);

		// Bow full draw (20 ticks) reduces FOV by 15% when enabled, unchanged when disabled
		assertEquals(0.85f, CustomFov.computeModifier(false, true, 1.0f, true, true, 20, 1.0f, 100f), 1e-5f);
		assertEquals(1.0f, CustomFov.computeModifier(false, true, 1.0f, true, false, 20, 1.0f, 100f), 1e-5f);

		// Flying toggle
		assertEquals(1.1f, CustomFov.computeModifier(true, true, 1.0f, false, true, 0, 1.0f, 100f), 1e-5f);
		assertEquals(1.0f, CustomFov.computeModifier(true, false, 1.0f, false, true, 0, 1.0f, 100f), 1e-5f);

		// Stripping sprint (+30%) and speed II (+40%) total multipliers cleanly recovers base speed
		double base = 0.1;
		double boosted = base * 1.3 * 1.4;
		double withoutSprint = CustomFov.stripTotalMultiplier(boosted, 0.3);
		assertEquals(base * 1.4, withoutSprint, 1e-9);
		double withoutBoth = CustomFov.stripTotalMultiplier(withoutSprint, 0.4);
		assertEquals(base, withoutBoth, 1e-9);
		// Safe against division by near-zero (e.g. extreme slowness)
		assertEquals(0.05, CustomFov.stripTotalMultiplier(0.05, -1.0), 1e-9);
	}

	@Test
	void armorThresholdAndCooldownLogic() {
		assertEquals(100.0f, ArmorAlert.durabilityPercent(0, 400), 1e-4f);
		assertEquals(20.0f, ArmorAlert.durabilityPercent(320, 400), 1e-4f);
		assertEquals(0.0f, ArmorAlert.durabilityPercent(400, 400), 1e-4f);
		assertEquals(100.0f, ArmorAlert.durabilityPercent(0, 0), 1e-4f);

		// Above threshold -> never alerts
		assertFalse(ArmorAlert.shouldAlert(21.0f, 20.0f, 10_000L, -1L, 15_000L));
		// At or below threshold with no prior alert -> alerts immediately
		assertTrue(ArmorAlert.shouldAlert(20.0f, 20.0f, 10_000L, -1L, 15_000L));
		// Within cooldown window -> suppressed
		assertFalse(ArmorAlert.shouldAlert(15.0f, 20.0f, 20_000L, 10_000L, 15_000L));
		// After cooldown elapses -> alerts again
		assertTrue(ArmorAlert.shouldAlert(15.0f, 20.0f, 25_000L, 10_000L, 15_000L));
	}

	@Test
	void windowTitleFormattingHandlesAllCombinations() {
		assertEquals("Visual Client 26.3 | 240 FPS | Alex | Survival",
				WindowTitle.formatTitle("Visual Client 26.3", true, 240, true, "Alex", true, "Survival"));

		assertEquals("Visual Client 26.3 | mc.example.net",
				WindowTitle.formatTitle("Visual Client 26.3", false, 144, false, "Alex", true, "mc.example.net"));

		assertEquals("120 FPS | Alex",
				WindowTitle.formatTitle("  ", true, 120, true, "Alex", true, ""));

		assertEquals("Minecraft 26.3",
				WindowTitle.formatTitle("", false, 60, false, null, false, null));

		WindowTitle wt = new WindowTitle();
		assertEquals("Visual Client 26.3", wt.effectivePrefix());
		wt.setCustomPrefixOverride("My Custom Title");
		assertEquals("My Custom Title", wt.effectivePrefix());
		wt.setCustomPrefixOverride(null);
		assertEquals("Visual Client 26.3", wt.effectivePrefix());
	}

	@Test
	void deathMarkerDistanceClearAndCoordinateFormatting() {
		DeathMarker.Marker m = new DeathMarker.Marker(100.5, 64.0, -50.2, "minecraft:overworld");
		assertEquals("X: 100, Y: 64, Z: -51 (Overworld)", DeathMarker.formatCoordinates(m));
		assertEquals("Nether", DeathMarker.dimensionLabel("minecraft:the_nether"));
		assertEquals("End", DeathMarker.dimensionLabel("minecraft:the_end"));

		// Inside 4-block radius in same dimension -> clear
		assertTrue(DeathMarker.shouldAutoClear(102.5, 64.0, -50.2, "minecraft:overworld", m, DeathMarker.AUTO_CLEAR_RADIUS));
		// Exactly on 4-block boundary -> clear
		assertTrue(DeathMarker.shouldAutoClear(104.5, 64.0, -50.2, "minecraft:overworld", m, DeathMarker.AUTO_CLEAR_RADIUS));
		// Outside 4-block radius -> keep
		assertFalse(DeathMarker.shouldAutoClear(104.6, 64.0, -50.2, "minecraft:overworld", m, DeathMarker.AUTO_CLEAR_RADIUS));
		// Different dimension even at exact same coordinates -> keep
		assertFalse(DeathMarker.shouldAutoClear(100.5, 64.0, -50.2, "minecraft:the_nether", m, DeathMarker.AUTO_CLEAR_RADIUS));

		// Toggling Death Marker off clears stored marker
		DeathMarker dm = new DeathMarker();
		dm.setEnabled(true);
		dm.setMarker(m);
		assertNotNull(dm.currentMarker());
		dm.setEnabled(false);
		assertNull(dm.currentMarker());
	}

	@Test
	void hitMarkerDecayAndExpandMath() {
		assertEquals(1.0f, HitMarker.decayAlpha(0L, 200L), 1e-5f);
		assertEquals(0.25f, HitMarker.decayAlpha(100L, 200L), 1e-5f);
		assertEquals(0.0f, HitMarker.decayAlpha(200L, 200L), 1e-5f);
		assertEquals(0.0f, HitMarker.decayAlpha(300L, 200L), 1e-5f);
		assertEquals(0.0f, HitMarker.decayAlpha(-10L, 200L), 1e-5f);
		assertEquals(0.0f, HitMarker.decayAlpha(10L, 0L), 1e-5f);

		float e0 = HitMarker.expandOffset(0L, 200L);
		float eMid = HitMarker.expandOffset(100L, 200L);
		float eEnd = HitMarker.expandOffset(200L, 200L);
		assertEquals(0.0f, e0, 1e-5f);
		assertTrue(eMid > e0 && eMid < eEnd);
		assertEquals(2.5f, eEnd, 1e-5f);

		HitMarker hm = new HitMarker();
		hm.setEnabled(true);
		hm.trigger(500L);
		assertEquals(500L, hm.lastHitMs());
		hm.setEnabled(false);
		assertEquals(-1L, hm.lastHitMs());
	}

	@Test
	void screenFxKillEffectsCameraShieldAndToggleSprintHelpers() {
		// ScreenEffects low-health severity & heartbeat pulse bounds
		assertEquals(0.0f, ScreenEffects.lowHealthSeverity(12f, 8f), 1e-5f);
		assertEquals(0.35f, ScreenEffects.lowHealthSeverity(8f, 8f), 1e-5f);
		assertTrue(ScreenEffects.lowHealthSeverity(2f, 8f) > 0.8f);
		for (double t = 0.0; t < 2.0; t += 0.05) {
			float p = ScreenEffects.heartbeatPulse(t, 0.8f);
			assertTrue(p >= 0.0f && p <= 1.0f);
		}

		// KillEffects transition & progress
		assertFalse(KillEffects.detectDeathTransition(null, false));
		assertFalse(KillEffects.detectDeathTransition(false, false));
		assertFalse(KillEffects.detectDeathTransition(true, true));
		assertTrue(KillEffects.detectDeathTransition(true, false));
		assertEquals(0.5f, KillEffects.burstProgress(600L, 1200L), 1e-5f);
		assertEquals(-1.0f, KillEffects.burstProgress(1200L, 1200L), 1e-5f);

		// CameraTweaks distance clamping
		assertEquals(4.0f, CameraTweaks.resolveDistance(8.0f, false, 4.0f), 1e-5f);
		assertEquals(8.0f, CameraTweaks.resolveDistance(8.0f, true, 4.0f), 1e-5f);
		assertEquals(10.0f, CameraTweaks.resolveDistance(15.0f, true, 4.0f), 1e-5f);
		assertEquals(2.0f, CameraTweaks.resolveDistance(0.5f, true, 4.0f), 1e-5f);

		// LowShield transform guard & cooldown rising edge
		LowShield ls = new LowShield();
		assertFalse(ls.shouldTransform(false));
		assertTrue(ls.shouldTransform(true));
		ls.onlyWhenBlocking.set(false);
		assertTrue(ls.shouldTransform(false));
		assertTrue(LowShield.enteredCooldown(false, true));
		assertFalse(LowShield.enteredCooldown(true, true));
		assertFalse(LowShield.enteredCooldown(true, false));

		// ToggleSprint rising-edge toggle sneak state machine
		assertTrue(ToggleSprint.nextToggleState(false, true, false));
		assertTrue(ToggleSprint.nextToggleState(true, true, true));
		assertTrue(ToggleSprint.nextToggleState(true, false, true));
		assertFalse(ToggleSprint.nextToggleState(true, true, false));
	}
}
