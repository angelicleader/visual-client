package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualsWorldBatch;
import dev.angelicleader.visual.modules.utilities.ChatAlerts;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import dev.angelicleader.visual.modules.visuals.CustomHitboxes;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisualsWorldBatchTest {
	@Test
	void registersAllTenNonHudModulesDisabledByDefault() {
		ModuleManager mm = new ModuleManager();
		VisualsWorldBatch.registerAll(mm);

		assertEquals(10, mm.getModules().size());
		assertEquals(7, mm.byCategory(Category.VISUALS).size());
		assertEquals(3, mm.byCategory(Category.UTILITIES).size());
		assertEquals(0, mm.byCategory(Category.HUD).size());

		for (Module m : mm.getModules()) {
			assertFalse(m.isEnabled(), "Module should default to disabled: " + m.getName());
			assertFalse(m.getName().isBlank());
			assertFalse(m.getDescription().isBlank());
		}

		assertNotNull(mm.get(SkyColor.class));
		assertNotNull(mm.get(CloudTweaks.class));
		assertNotNull(mm.get(SmoothCamera.class));
		assertNotNull(mm.get(EntityScale.class));
		assertNotNull(mm.get(FlatItems.class));
		assertNotNull(mm.get(ItemSway.class));
		assertNotNull(mm.get(CustomHitboxes.class));
		assertNotNull(mm.get(SoundMuffler.class));
		assertNotNull(mm.get(ScreenshotPlus.class));
		assertNotNull(mm.get(ChatAlerts.class));
	}

	@Test
	void settingsRoundtripThroughConfigManager(@TempDir Path tempDir) {
		ModuleManager original = new ModuleManager();
		VisualsWorldBatch.registerAll(original);

		SkyColor sky = original.get(SkyColor.class);
		sky.setEnabled(true);
		sky.mode.set("Rainbow");
		sky.rainbowSpeed.set(2.5);
		sky.tintSunrise.set(true);

		CloudTweaks clouds = original.get(CloudTweaks.class);
		clouds.heightOffset.set(48.0);
		clouds.customColor.set(true);
		clouds.opacity.set(70.0);

		SmoothCamera smooth = original.get(SmoothCamera.class);
		smooth.activation.set("Hold Key");
		smooth.smoothness.set(14.5);

		EntityScale scale = original.get(EntityScale.class);
		scale.scale.set(0.75);
		scale.targetMode.set("Players");

		FlatItems flat = original.get(FlatItems.class);
		flat.bobbing.set(true);
		flat.spinSpeed.set(3.2);
		flat.scale.set(1.25);
		flat.layFlat.set(true);

		ItemSway sway = original.get(ItemSway.class);
		sway.strength.set(1.8);
		sway.tilt.set(1.4);
		sway.affectOffhand.set(false);

		CustomHitboxes hitboxes = original.get(CustomHitboxes.class);
		hitboxes.items.set(true);
		hitboxes.lineThickness.set(2.5);
		hitboxes.showEyeLine.set(false);

		SoundMuffler muffler = original.get(SoundMuffler.class);
		muffler.volume.set(25.0);
		muffler.explosions.set(true);
		muffler.villagers.set(false);

		ScreenshotPlus ss = original.get(ScreenshotPlus.class);
		ss.soundStyle.set("Chime");
		ss.hideChatMessage.set(true);

		ChatAlerts alerts = original.get(ChatAlerts.class);
		alerts.cooldown.set(6.5);
		alerts.matchInvites.set(true);
		alerts.ignoreOwnMessages.set(false);

		ConfigManager saver = new ConfigManager(original, tempDir.resolve("config.json"));
		JsonObject saved = saver.toJson();

		ModuleManager reloaded = new ModuleManager();
		VisualsWorldBatch.registerAll(reloaded);
		ConfigManager loader = new ConfigManager(reloaded, tempDir.resolve("config.json"));
		assertEquals(0, loader.fromJson(saved));

		assertTrue(reloaded.get(SkyColor.class).isEnabled());
		assertEquals("Rainbow", reloaded.get(SkyColor.class).mode.get());
		assertEquals(2.5, reloaded.get(SkyColor.class).rainbowSpeed.get(), 1e-6);
		assertTrue(reloaded.get(SkyColor.class).tintSunrise.isEnabled());

		assertEquals(48.0, reloaded.get(CloudTweaks.class).heightOffset.get(), 1e-6);
		assertTrue(reloaded.get(CloudTweaks.class).customColor.isEnabled());
		assertEquals(70.0, reloaded.get(CloudTweaks.class).opacity.get(), 1e-6);

		assertEquals("Hold Key", reloaded.get(SmoothCamera.class).activation.get());
		assertEquals(14.5, reloaded.get(SmoothCamera.class).smoothness.get(), 1e-6);

		assertEquals(0.75, reloaded.get(EntityScale.class).scale.get(), 1e-6);
		assertEquals("Players", reloaded.get(EntityScale.class).targetMode.get());

		assertTrue(reloaded.get(FlatItems.class).bobbing.isEnabled());
		assertEquals(3.2, reloaded.get(FlatItems.class).spinSpeed.get(), 1e-6);
		assertEquals(1.25, reloaded.get(FlatItems.class).scale.get(), 1e-6);
		assertTrue(reloaded.get(FlatItems.class).layFlat.isEnabled());

		assertEquals(1.8, reloaded.get(ItemSway.class).strength.get(), 1e-6);
		assertEquals(1.4, reloaded.get(ItemSway.class).tilt.get(), 1e-6);
		assertFalse(reloaded.get(ItemSway.class).affectOffhand.isEnabled());

		assertTrue(reloaded.get(CustomHitboxes.class).items.isEnabled());
		assertEquals(2.5, reloaded.get(CustomHitboxes.class).lineThickness.get(), 1e-6);
		assertFalse(reloaded.get(CustomHitboxes.class).showEyeLine.isEnabled());

		assertEquals(25.0, reloaded.get(SoundMuffler.class).volume.get(), 1e-6);
		assertTrue(reloaded.get(SoundMuffler.class).explosions.isEnabled());
		assertFalse(reloaded.get(SoundMuffler.class).villagers.isEnabled());

		assertEquals("Chime", reloaded.get(ScreenshotPlus.class).soundStyle.get());
		assertTrue(reloaded.get(ScreenshotPlus.class).hideChatMessage.isEnabled());

		assertEquals(6.5, reloaded.get(ChatAlerts.class).cooldown.get(), 1e-6);
		assertTrue(reloaded.get(ChatAlerts.class).matchInvites.isEnabled());
		assertFalse(reloaded.get(ChatAlerts.class).ignoreOwnMessages.isEnabled());
	}

	@Test
	void soundMufflerFiltersSelectedCategoriesAndAppliesVolume() {
		SoundMuffler sm = new SoundMuffler();
		sm.volume.set(0.0);

		// Enabled by default: weather, portal, beacon, elytra, villagers, endermen
		assertEquals(0.0f, sm.volumeMultiplier("weather.rain", true), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("entity.lightning_bolt.thunder", false), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("block.portal.ambient", false), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("block.beacon.ambient", false), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("item.elytra.flying", false), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("entity.villager.ambient", false), 1e-6f);
		assertEquals(0.0f, sm.volumeMultiplier("entity.enderman.scream", false), 1e-6f);

		// Explosions disabled by default; normal sounds always untouched
		assertEquals(1.0f, sm.volumeMultiplier("entity.generic.explode", false), 1e-6f);
		assertEquals(1.0f, sm.volumeMultiplier("block.stone.step", false), 1e-6f);
		assertEquals(1.0f, sm.volumeMultiplier("ui.button.click", false), 1e-6f);

		// Enable explosions and attenuate to 35%
		sm.explosions.set(true);
		sm.volume.set(35.0);
		assertEquals(0.35f, sm.volumeMultiplier("entity.generic.explode", false), 1e-6f);
		assertEquals(0.35f, sm.volumeMultiplier("block.portal.trigger", false), 1e-6f);

		// Disabling villagers stops muffling them
		sm.villagers.set(false);
		assertEquals(1.0f, sm.volumeMultiplier("entity.villager.yes", false), 1e-6f);
	}

	@Test
	void chatAlertsMatchesMentionsKeywordsIgnoresOwnAndEnforcesCooldown() {
		ChatAlerts ca = new ChatAlerts();
		ca.cooldown.set(5.0);
		ca.setCustomKeywords(List.of("diamond", "boss"));

		// Matches own username with formatting codes stripped
		assertEquals("Steve", ca.evaluate("§a<Alex> §fHey Steve, come here!", "Steve", "Alex", 10_000L));

		// Cooldown blocks a second alert within 5 seconds
		assertNull(ca.evaluate("<Alex> Steve are you there?", "Steve", "Alex", 12_000L));

		// After cooldown expires, custom keyword matches
		assertEquals("diamond", ca.evaluate("<Alex> Found a diamond vein!", "Steve", "Alex", 15_500L));

		// Whole-word boundary prevents false positives inside longer words
		assertNull(ca.evaluate("<Alex> Steveson went mining", "Steve", "Alex", 25_000L));

		// Ignores own messages (by sender metadata or chat prefix)
		assertNull(ca.evaluate("<Steve> I found a boss!", "Steve", "Steve", 35_000L));
		assertNull(ca.evaluate("[VIP] Steve: boss incoming", "Steve", null, 36_000L));
		assertNull(ca.evaluate("<Steve> mentioning Steve", "Steve", null, 37_000L));

		// Timestamps in messages do not fool own-message detection
		assertEquals("boss", ca.evaluate("[12:34] <Alex> boss spawned!", "Steve", "Alex", 45_000L));

		// Disabling ignore-own allows own messages to trigger (without false-matching the <Steve> prefix)
		ca.ignoreOwnMessages.set(false);
		assertEquals("boss", ca.evaluate("<Steve> boss test", "Steve", "Steve", 55_000L));
		assertEquals("Steve", ca.evaluate("<Steve> hey Steve!", "Steve", "Steve", 61_000L));

		// Whispers preset enabled by default
		assertEquals("Whisper", ca.evaluate("Alex whispers to you: hello", "Steve", null, 70_000L));
	}

	@Test
	void smoothCameraDampingIsFrameRateIndependentAndConservesDisplacement() {
		// Frame-rate independence: two half-steps equal one full step
		double oneStep = SmoothCamera.stepFraction(0.1, 10.0, 1.0);
		double half = SmoothCamera.stepFraction(0.05, 10.0, 1.0);
		double combined = 1.0 - (1.0 - half) * (1.0 - half);
		assertEquals(oneStep, combined, 1e-12);

		// Higher smoothness means smaller per-frame step fraction (slower, smoother glide)
		double snappy = SmoothCamera.stepFraction(0.016, 2.0, 1.0);
		double silky = SmoothCamera.stepFraction(0.016, 16.0, 1.0);
		assertTrue(snappy > silky && silky > 0.0 && snappy < 1.0);

		// Zero or negative dt produces zero step
		assertEquals(0.0, SmoothCamera.stepFraction(0.0, 8.0, 1.0));
		assertEquals(0.0, SmoothCamera.stepFraction(-0.05, 8.0, 1.0));

		// Total displacement converges cleanly to exact mouse impulse without overshoot
		SmoothCamera sc = new SmoothCamera();
		sc.smoothness.set(6.0);
		double totalX = 0.0;
		double totalY = 0.0;
		double[] first = sc.filter(100.0, -50.0, 0.016);
		totalX += first[0];
		totalY += first[1];
		assertTrue(first[0] > 0.0 && first[0] < 100.0);
		assertTrue(first[1] < 0.0 && first[1] > -50.0);

		for (int i = 0; i < 400; i++) {
			double[] step = sc.filter(0.0, 0.0, 0.016);
			totalX += step[0];
			totalY += step[1];
			assertTrue(totalX <= 100.0 + 1e-9);
			assertTrue(totalY >= -50.0 - 1e-9);
		}
		assertEquals(100.0, totalX, 1e-4);
		assertEquals(-50.0, totalY, 1e-4);
		assertEquals(0.0, sc.pendingX(), 1e-4);
		assertEquals(0.0, sc.pendingY(), 1e-4);
	}

	@Test
	void skyColorRainbowAndTintMathProduceValidRgb() {
		// Primary hues at full saturation & brightness
		assertEquals(0xFFFF0000, SkyColor.hsbToRgb(0.0f, 1.0f, 1.0f));
		assertEquals(0xFF00FF00, SkyColor.hsbToRgb(1.0f / 3.0f, 1.0f, 1.0f));
		assertEquals(0xFF0000FF, SkyColor.hsbToRgb(2.0f / 3.0f, 1.0f, 1.0f));
		// Hue wraps cleanly
		assertEquals(SkyColor.hsbToRgb(0.25f, 0.8f, 0.9f), SkyColor.hsbToRgb(1.25f, 0.8f, 0.9f));

		float[] c0 = SkyColor.rainbowRgb(0L, 1.0f, 0.8f, 1.0f);
		float[] c1 = SkyColor.rainbowRgb(4000L, 1.0f, 0.8f, 1.0f);
		for (int i = 0; i < 3; i++) {
			assertTrue(c0[i] >= 0.0f && c0[i] <= 1.0f);
			assertTrue(c1[i] >= 0.0f && c1[i] <= 1.0f);
		}
		assertNotEquals(c0[0], c1[0], 0.05f);

		// Tint blending at 50%
		SkyColor sc = new SkyColor();
		sc.mode.set("Tint");
		sc.color.set(0xFF0000FF);
		sc.tintStrength.set(50.0);
		float[] tinted = sc.computeRgb(1.0f, 0.0f, 0.0f, 0L);
		assertEquals(0.5f, tinted[0], 1e-3f);
		assertEquals(0.0f, tinted[1], 1e-3f);
		assertEquals(0.5f, tinted[2], 1e-3f);
	}

	@Test
	void cloudEntityItemSwayAndScreenshotHelpersWork() {
		// CloudTweaks tint + opacity + height
		CloudTweaks ct = new CloudTweaks();
		ct.heightOffset.set(32.0);
		assertEquals(224.0f, ct.adjustHeight(192.0f), 1e-6f);
		int tinted = CloudTweaks.tintArgb(0xFFFFFFFF, 0xFF0000FF, 0.5f, 0.5f);
		assertEquals(128, tinted >>> 24);
		assertEquals(128, (tinted >> 16) & 0xFF);
		assertEquals(255, tinted & 0xFF);

		// EntityScale target rules
		EntityScale es = new EntityScale();
		es.targetMode.set("Self Only");
		assertTrue(es.matchesTarget(true, true, false));
		assertFalse(es.matchesTarget(false, true, false));
		es.targetMode.set("Players");
		assertTrue(es.matchesTarget(false, true, false));
		assertFalse(es.matchesTarget(false, false, false));
		es.targetMode.set("All Living");
		es.affectBabies.set(false);
		assertFalse(es.matchesTarget(false, false, true));
		assertTrue(es.matchesTarget(false, false, false));

		// FlatItems spin math
		assertEquals(1.25f, FlatItems.computeSpin(40.0f, 1.25f, 0.0f), 1e-6f);
		assertEquals(3.25f, FlatItems.computeSpin(40.0f, 1.25f, 1.0f), 1e-6f);
		assertEquals(9.25f, FlatItems.computeSpin(40.0f, 1.25f, 4.0f), 1e-6f);

		// ItemSway clamping & decay
		ItemSway sway = new ItemSway();
		sway.maxAngle.set(10.0);
		sway.stepSway(200.0f, -200.0f, 0.0);
		assertEquals(10.0f, sway.swayYaw(), 1e-5f);
		assertEquals(-10.0f, sway.swayPitch(), 1e-5f);
		sway.stepSway(0.0f, 0.0f, 0.1);
		assertTrue(Math.abs(sway.swayYaw()) < 10.0f);
		assertTrue(Math.abs(sway.swayPitch()) < 10.0f);

		// ScreenshotPlus filename fallback extractor
		assertEquals("2026-12-07_07.10.00.png", ScreenshotPlus.extractFilename("Saved screenshot as 2026-12-07_07.10.00.png"));
	}
}
