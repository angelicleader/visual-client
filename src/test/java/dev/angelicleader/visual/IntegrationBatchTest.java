package dev.angelicleader.visual;

import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualModules;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.hud.ArmorHud;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.CooldownsHud;
import dev.angelicleader.visual.modules.hud.Coordinates;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.modules.hud.NotificationsHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.hud.Watermark;
import dev.angelicleader.visual.modules.utilities.ArmorAlert;
import dev.angelicleader.visual.modules.utilities.ChatAlerts;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import dev.angelicleader.visual.modules.utilities.ToggleSprint;
import dev.angelicleader.visual.modules.utilities.WindowTitle;
import dev.angelicleader.visual.modules.visuals.Breadcrumbs;
import dev.angelicleader.visual.modules.visuals.BreakHighlight;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import dev.angelicleader.visual.modules.visuals.ChunkBorders;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import dev.angelicleader.visual.modules.visuals.CustomFov;
import dev.angelicleader.visual.modules.visuals.CustomHitboxes;
import dev.angelicleader.visual.modules.visuals.DamagePopups;
import dev.angelicleader.visual.modules.visuals.DeathMarker;
import dev.angelicleader.visual.modules.visuals.EnergyCape;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import dev.angelicleader.visual.modules.visuals.FireAura;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import dev.angelicleader.visual.modules.visuals.Footsteps;
import dev.angelicleader.visual.modules.visuals.Halo;
import dev.angelicleader.visual.modules.visuals.HitMarker;
import dev.angelicleader.visual.modules.visuals.HitParticles;
import dev.angelicleader.visual.modules.visuals.ItemGlow;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import dev.angelicleader.visual.modules.visuals.JumpCircles;
import dev.angelicleader.visual.modules.visuals.KillEffects;
import dev.angelicleader.visual.modules.visuals.LightOverlay;
import dev.angelicleader.visual.modules.visuals.LowShield;
import dev.angelicleader.visual.modules.visuals.OrbitGems;
import dev.angelicleader.visual.modules.visuals.OrbitRings;
import dev.angelicleader.visual.modules.visuals.PearlTrajectory;
import dev.angelicleader.visual.modules.visuals.ScreenEffects;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import dev.angelicleader.visual.modules.visuals.SwingArc;
import dev.angelicleader.visual.modules.visuals.TargetEsp;
import dev.angelicleader.visual.modules.visuals.Waypoints;
import dev.angelicleader.visual.modules.visuals.Wings;
import dev.angelicleader.visual.modules.visuals.WorldParticles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Integration checks verifying all 72 modules (32 existing + 40 new non-HUD) register and serialize cleanly together. */
class IntegrationBatchTest {
	private static final List<Class<? extends Module>> NEW_40_MODULES = List.of(
			// visuals-3d (10)
			JumpCircles.class, TargetEsp.class, Halo.class, Wings.class, HitParticles.class,
			WorldParticles.class, Footsteps.class, PearlTrajectory.class, DamagePopups.class, OrbitRings.class,
			// visuals-fx (10)
			Breadcrumbs.class, SwingArc.class, FireAura.class, EnergyCape.class, BreakHighlight.class,
			Waypoints.class, ChunkBorders.class, LightOverlay.class, ItemGlow.class, OrbitGems.class,
			// visuals-util (10)
			CameraTweaks.class, CustomFov.class, ScreenEffects.class, HitMarker.class, KillEffects.class,
			DeathMarker.class, LowShield.class, ArmorAlert.class, ToggleSprint.class, WindowTitle.class,
			// visuals-world (10)
			SkyColor.class, CloudTweaks.class, SmoothCamera.class, EntityScale.class, FlatItems.class,
			ItemSway.class, CustomHitboxes.class, SoundMuffler.class, ScreenshotPlus.class, ChatAlerts.class);

	private static ModuleManager registerAllClientModules() {
		ModuleManager modules = new ModuleManager();
		modules.register(new ClientSettings());
		modules.register(new NameProtect());
		modules.register(new Crosshair());
		modules.register(new Watermark());
		modules.register(new TargetHud());
		modules.register(new PotionHud());
		modules.register(new Hotkeys());
		modules.register(new ArrayListHud());
		modules.register(new NotificationsHud());
		modules.register(new Coordinates());
		modules.register(new FpsHud());
		modules.register(new ArmorHud());
		modules.register(new KeystrokesHud());
		modules.register(new CooldownsHud());
		VisualModules.registerAll(modules);
		return modules;
	}

	@Test
	void all72ModulesRegisterWithZeroDuplicatesAndZeroNewHudModules() {
		ModuleManager modules = registerAllClientModules();
		assertEquals(72, modules.getModules().size(), "Expected 32 original + 40 new = 72 modules");
		assertEquals(11, modules.byCategory(Category.HUD).size(), "Expected exactly 11 original HUD modules");
		assertEquals(49, modules.byCategory(Category.VISUALS).size(), "Expected 15 original + 34 new Visuals modules");
		assertEquals(12, modules.byCategory(Category.UTILITIES).size(), "Expected 6 original + 6 new Utilities modules");

		long hudInstances = modules.getModules().stream().filter(m -> m instanceof HudModule).count();
		assertEquals(11L, hudInstances, "No new module may extend HudModule");

		assertEquals(40, NEW_40_MODULES.size());
		for (Class<? extends Module> type : NEW_40_MODULES) {
			Module m = modules.get(type);
			assertNotNull(m, "Missing module: " + type.getSimpleName());
			assertFalse(m instanceof HudModule, type.getSimpleName() + " must not be a HudModule");
			assertNotEquals(Category.HUD, m.getCategory(), type.getSimpleName() + " must not be in HUD category");
			assertFalse(m.isEnabled(), type.getSimpleName() + " must default to disabled");
		}
	}

	@Test
	void configRoundTripsAll72ModulesCleanly(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("config.json");
		ModuleManager saved = registerAllClientModules();
		for (Class<? extends Module> type : NEW_40_MODULES) {
			saved.get(type).setEnabled(true);
		}
		new ConfigManager(saved, file).save();

		ModuleManager loaded = registerAllClientModules();
		ConfigManager cm = new ConfigManager(loaded, file);
		assertTrue(cm.load());
		for (Class<? extends Module> type : NEW_40_MODULES) {
			assertTrue(loaded.get(type).isEnabled(), "Expected persisted enabled state for " + type.getSimpleName());
		}
	}
}
