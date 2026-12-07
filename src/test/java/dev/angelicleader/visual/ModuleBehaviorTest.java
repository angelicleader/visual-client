package dev.angelicleader.visual;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.hud.CooldownTracker;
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
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.FreeLook;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.HitColor;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import dev.angelicleader.visual.modules.visuals.Trails;
import dev.angelicleader.visual.modules.visuals.Zoom;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.notification.NotificationManager;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.setting.Setting;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for every registered module: toggling, keybinds, toggle notifications,
 * setting validation and conditional visibility, functional behaviour, and full config round-trip.
 */
class ModuleBehaviorTest {
	private static ModuleManager registerAllModules() {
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
	void all72ModulesRegisterWithUniqueNamesAndValidCategories() {
		ModuleManager mm = registerAllModules();
		assertEquals(72, mm.getModules().size());
		assertEquals(49, mm.byCategory(Category.VISUALS).size());
		assertEquals(11, mm.byCategory(Category.HUD).size());
		assertEquals(12, mm.byCategory(Category.UTILITIES).size());

		Set<String> names = new HashSet<>();
		for (Module m : mm.getModules()) {
			assertTrue(names.add(m.getName().toLowerCase()), "Unique name: " + m.getName());
			assertFalse(m.getDescription().isBlank(), "Non-empty description: " + m.getName());
			assertNotNull(m.getCategory());
			if (m.getCategory() == Category.HUD) {
				assertInstanceOf(HudModule.class, m, "HUD category module must extend HudModule: " + m.getName());
			}
		}
	}

	@Test
	void everyNonClientModuleTogglesAndFiresNotificationsCorrectly() {
		ModuleManager mm = registerAllModules();
		ClientSettings cs = mm.get(ClientSettings.class);
		NotificationManager nm = new NotificationManager(() -> 1000L);
		List<String> events = new ArrayList<>();
		mm.addToggleListener((m, on) -> {
			events.add(m.getName() + ":" + on);
			if (cs.toggleNotifications.isEnabled() && m.isVisibleInArrayList()) {
				nm.push(m.getName(), on ? "Module enabled" : "Module disabled",
						on ? Notification.Type.SUCCESS : Notification.Type.ERROR, 2800);
			}
		});

		for (Module m : mm.getModules()) {
			if (m instanceof ClientSettings) {
				m.setEnabled(false);
				assertTrue(m.isEnabled(), "ClientSettings must stay enabled");
				continue;
			}
			boolean initial = m.isEnabled();
			int beforeEvents = events.size();
			m.toggle();
			assertEquals(!initial, m.isEnabled(), "First toggle flips " + m.getName());
			assertEquals(beforeEvents + 1, events.size());
			assertEquals(m.getName() + ":" + (!initial), events.getLast());

			// setting same state is a no-op
			m.setEnabled(!initial);
			assertEquals(beforeEvents + 1, events.size(), "Redundant setEnabled must not re-fire listener");

			m.toggle();
			assertEquals(initial, m.isEnabled(), "Second toggle restores " + m.getName());
			assertEquals(beforeEvents + 2, events.size());
		}

		// disabling toggleNotifications stops notification creation
		nm.clear();
		cs.toggleNotifications.set(false);
		mm.get(FullBright.class).toggle();
		assertTrue(nm.getActive().isEmpty(), "No notifications when toggleNotifications is off");

		cs.toggleNotifications.set(true);
		mm.get(FullBright.class).toggle();
		assertEquals(1, nm.getActive().size(), "Notification pushed when toggleNotifications is on");
		assertEquals("Full Bright", nm.getActive().getFirst().title());
	}

	@Test
	void keybindsToggleBoundModulesAndRespectUnbind() {
		ModuleManager mm = registerAllModules();
		FullBright fb = mm.get(FullBright.class);
		CustomFog cf = mm.get(CustomFog.class);
		assertFalse(fb.isEnabled());
		assertFalse(cf.isEnabled());

		fb.getBind().set(InputConstants.KEY_F);
		cf.getBind().set(InputConstants.KEY_F);
		assertEquals(2, mm.onKeyPressed(InputConstants.KEY_F));
		assertTrue(fb.isEnabled());
		assertTrue(cf.isEnabled());

		assertEquals(0, mm.onKeyPressed(InputConstants.KEY_G));
		fb.getBind().set(BindSetting.NONE);
		assertEquals(1, mm.onKeyPressed(InputConstants.KEY_F));
		assertTrue(fb.isEnabled(), "Unbound module stays unchanged");
		assertFalse(cf.isEnabled(), "Still-bound module toggles off");
	}

	@Test
	void conditionalSettingVisibilityTracksParentSettings() {
		// Crosshair: Color visible only when Accent Color is off
		Crosshair crosshair = new Crosshair();
		BoolSetting chAccent = (BoolSetting) crosshair.getSetting("Accent Color");
		Setting<?> chColor = crosshair.getSetting("Color");
		assertFalse(chColor.isVisible());
		chAccent.set(false);
		assertTrue(chColor.isVisible());

		// Zoom: Speed visible only when Smooth is on
		Zoom zoom = new Zoom();
		assertTrue(zoom.speed.isVisible());
		zoom.smooth.set(false);
		assertFalse(zoom.speed.isVisible());

		// Atmosphere: Time, Cycle Speed, Intensity visibility
		Atmosphere atm = new Atmosphere();
		assertTrue(atm.time.isVisible(), "Default Fixed shows Time");
		assertFalse(atm.cycleSpeed.isVisible(), "Default Fixed hides Cycle Speed");
		assertFalse(atm.intensity.isVisible(), "Default Clear hides Intensity");
		atm.timeMode.set("Server");
		assertFalse(atm.time.isVisible());
		assertFalse(atm.cycleSpeed.isVisible());
		atm.timeMode.set("Cycle");
		assertTrue(atm.time.isVisible());
		assertTrue(atm.cycleSpeed.isVisible());
		atm.weather.set("Rain");
		assertTrue(atm.intensity.isVisible());
		atm.weather.set("Server");
		assertFalse(atm.intensity.isVisible());

		// CustomFog: Start/End visible only in Distance mode; Color visible only when Custom Color on
		CustomFog fog = new CustomFog();
		assertTrue(fog.start.isVisible());
		assertTrue(fog.end.isVisible());
		fog.mode.set("Off");
		assertFalse(fog.start.isVisible());
		assertFalse(fog.end.isVisible());
		assertTrue(fog.color.isVisible());
		fog.customColor.set(false);
		assertFalse(fog.color.isVisible());

		// AspectRatio: Ratio visible only in Custom preset
		AspectRatio ar = new AspectRatio();
		assertFalse(ar.custom.isVisible());
		ar.preset.set("Custom");
		assertTrue(ar.custom.isVisible());

		// BlockOverlay: Line Width / Outline Color / Fill Color / Fill Opacity
		BlockOverlay bo = new BlockOverlay();
		assertTrue(bo.width.isVisible());
		bo.outline.set(false);
		assertFalse(bo.width.isVisible());
		assertFalse(bo.outlineColor.isVisible());
		assertFalse(bo.fillColor.isVisible());
		assertTrue(bo.fillOpacity.isVisible());
		bo.useAccent.set(false);
		assertFalse(bo.outlineColor.isVisible());
		bo.outline.set(true);
		assertTrue(bo.outlineColor.isVisible());
		assertTrue(bo.fillColor.isVisible());
		assertFalse(bo.fillOpacity.isVisible());

		// RenderTweaks: Fire Offset (only Low) & Blue Fire (not Hidden)
		RenderTweaks rt = new RenderTweaks();
		assertTrue(rt.fireHeight.isVisible());
		assertTrue(rt.blueFire.isVisible());
		rt.fire.set("Vanilla");
		assertFalse(rt.fireHeight.isVisible());
		assertTrue(rt.blueFire.isVisible());
		rt.fire.set("Hidden");
		assertFalse(rt.fireHeight.isVisible());
		assertFalse(rt.blueFire.isVisible());

		// ChinaHat & Trails: custom color hidden while Accent Color on
		ChinaHat hat = new ChinaHat();
		assertFalse(hat.first.isVisible());
		hat.useAccent.set(false);
		assertTrue(hat.first.isVisible());

		Trails trails = new Trails();
		assertFalse(trails.color.isVisible());
		trails.useAccent.set(false);
		assertTrue(trails.color.isVisible());

		// ChatHelper: Time Format visible only when Timestamps on
		ChatHelper chat = new ChatHelper();
		assertTrue(chat.format.isVisible());
		chat.timestamps.set(false);
		assertFalse(chat.format.isVisible());
	}

	@Test
	void fullBrightAppliesStrengthAndClearsDarkness() {
		FullBright fb = new FullBright();
		LightmapRenderState state = new LightmapRenderState();
		state.nightVisionEffectIntensity = 0.2f;
		state.brightness = 0.3f;
		state.darknessEffectScale = 0.8f;

		fb.strength.set(50.0);
		fb.apply(state);
		assertEquals(0.5f, state.nightVisionEffectIntensity, 1e-5f);
		assertEquals(1.0f, state.brightness, 1e-5f);
		assertEquals(0.0f, state.darknessEffectScale, 1e-5f);

		// Does not lower a stronger existing night vision effect
		state.nightVisionEffectIntensity = 0.9f;
		fb.apply(state);
		assertEquals(0.9f, state.nightVisionEffectIntensity, 1e-5f);
	}

	@Test
	void zoomFovScrollSensitivityAndDisableReset() {
		Zoom zoom = new Zoom();
		zoom.setEnabled(true);
		zoom.smooth.set(false);
		zoom.factor.set(4.0);

		// Not held -> no zoom
		assertEquals(70f, zoom.applyFov(70f), 1e-4f);
		assertEquals(1.0, zoom.sensitivityScale(), 1e-9);
		assertFalse(zoom.onScroll(1.0), "Scroll ignored when zoom is not held");

		// Held -> instant 4x zoom
		zoom.setForced(true);
		assertEquals(17.5f, zoom.applyFov(70f), 1e-4f);
		assertEquals(0.25, zoom.sensitivityScale(), 1e-9);

		// Scroll up increases zoom factor, scroll down decreases it
		assertTrue(zoom.onScroll(1.0));
		float zoomedMore = zoom.applyFov(70f);
		assertTrue(zoomedMore < 17.5f, "Scrolling up zooms in further");

		zoom.sensitivity.set(false);
		assertEquals(1.0, zoom.sensitivityScale(), 1e-9);

		zoom.scroll.set(false);
		assertFalse(zoom.onScroll(1.0), "Scroll ignored when Scroll Adjust is off");

		// Disabling resets current factor and forced flag
		zoom.setEnabled(false);
		assertEquals(1.0, zoom.currentFactor(), 1e-9);
		assertFalse(zoom.isHeld());
	}

	@Test
	void atmosphereTimeWeatherAndPrecipitationModes() {
		Atmosphere atm = new Atmosphere();
		atm.setEnabled(true);

		// Time modes
		atm.timeMode.set("Server");
		assertEquals(12345L, atm.mapClock(12345L));

		atm.timeMode.set("Fixed");
		atm.time.set(18000.0);
		assertEquals(24000L + 18000L, atm.mapClock(24000L + 500L));

		atm.timeMode.set("Cycle");
		atm.time.set(6000.0);
		atm.cycleSpeed.set(20.0);
		atm.onTick();
		atm.onTick();
		assertEquals(6040L, atm.mapClock(0L));

		// Weather modes & intensity
		atm.weather.set("Server");
		assertTrue(atm.rainLevel() < 0);
		assertTrue(atm.thunderLevel() < 0);
		assertEquals(Biome.Precipitation.NONE, atm.precipitation(Biome.Precipitation.NONE));

		atm.weather.set("Clear");
		assertEquals(0f, atm.rainLevel());
		assertEquals(0f, atm.thunderLevel());

		atm.intensity.set(60.0);
		atm.weather.set("Rain");
		assertEquals(0.6f, atm.rainLevel(), 1e-5f);
		assertEquals(0f, atm.thunderLevel());
		assertEquals(Biome.Precipitation.RAIN, atm.precipitation(Biome.Precipitation.NONE));

		atm.weather.set("Thunder");
		atm.thunderStrength.set(60.0);
		assertEquals(0.6f, atm.rainLevel(), 1e-5f);
		assertEquals(0.6f, atm.thunderLevel(), 1e-5f);
		assertEquals(Biome.Precipitation.RAIN, atm.precipitation(Biome.Precipitation.SNOW));

		atm.weather.set("Snow");
		assertEquals(0.6f, atm.rainLevel(), 1e-5f);
		assertEquals(0f, atm.thunderLevel());
		assertEquals(Biome.Precipitation.SNOW, atm.precipitation(Biome.Precipitation.RAIN));
	}

	@Test
	void customFogAndNoFluidModifyFogDataAccurately() {
		CustomFog cf = new CustomFog();
		FogData fog = new FogData();
		fog.color.set(0.1f, 0.2f, 0.3f, 0.9f);

		cf.mode.set("Distance");
		cf.start.set(40.0);
		cf.end.set(20.0); // intentionally less than start -> must clamp to start + 1
		cf.hideEdge.set(true);
		cf.customColor.set(true);
		cf.color.set(0xFF336699);
		cf.apply(fog);

		assertEquals(40f, fog.environmentalStart, 1e-5f);
		assertEquals(41f, fog.environmentalEnd, 1e-5f);
		assertEquals(1.0E6F, fog.renderDistanceStart, 1f);
		assertEquals(1.0E6F, fog.renderDistanceEnd, 1f);
		assertEquals(0x33 / 255f, fog.color.x, 1e-3f);
		assertEquals(0x66 / 255f, fog.color.y, 1e-3f);
		assertEquals(0x99 / 255f, fog.color.z, 1e-3f);
		assertEquals(0.9f, fog.color.w, 1e-5f, "Alpha preserved");

		cf.mode.set("Off");
		cf.customColor.set(false);
		fog.color.set(0.5f, 0.5f, 0.5f, 1.0f);
		cf.apply(fog);
		assertEquals(1.0E6F, fog.environmentalStart, 1f);
		assertEquals(1.0E6F, fog.environmentalEnd, 1f);
		assertEquals(0.5f, fog.color.x, 1e-5f, "Color untouched when customColor off");

		NoFluid nf = new NoFluid();
		assertTrue(nf.affects(FogType.WATER));
		assertTrue(nf.affects(FogType.LAVA));
		assertFalse(nf.affects(FogType.NONE));
		nf.water.set(false);
		assertFalse(nf.affects(FogType.WATER));
		assertTrue(nf.affects(FogType.LAVA));

		FogData fluidFog = new FogData();
		fluidFog.skyEnd = 32f;
		fluidFog.cloudEnd = 48f;
		nf.distance.set(128.0);
		nf.apply(fluidFog);
		assertEquals(0f, fluidFog.environmentalStart);
		assertEquals(128f, fluidFog.environmentalEnd);
		assertEquals(128f, fluidFog.skyEnd);
		assertEquals(128f, fluidFog.cloudEnd);
	}

	@Test
	void aspectRatioRenderTweaksCustomHandHandAnimationsAndHitColor() {
		AspectRatio ar = new AspectRatio();
		ar.preset.set("4:3");
		assertEquals(4f / 3f, ar.ratio(), 1e-5f);
		ar.preset.set("5:4");
		assertEquals(5f / 4f, ar.ratio(), 1e-5f);
		ar.preset.set("16:10");
		assertEquals(16f / 10f, ar.ratio(), 1e-5f);
		ar.preset.set("1:1");
		assertEquals(1f, ar.ratio(), 1e-5f);
		ar.preset.set("Custom");
		ar.custom.set(2.25);
		assertEquals(2.25f, ar.ratio(), 1e-5f);

		RenderTweaks rt = new RenderTweaks();
		assertEquals(0.0, rt.hurtCamScale(), 1e-9);
		rt.hurtCam.set(35.0);
		assertEquals(0.35, rt.hurtCamScale(), 1e-9);

		// CustomHand transform: translation + mirroring + scale
		CustomHand ch = new CustomHand();
		ch.x.set(0.25);
		ch.y.set(-0.15);
		ch.z.set(0.4);
		ch.scale.set(0.5);
		ch.mirrorOffhand.set(true);

		PoseStack mainPose = new PoseStack();
		ch.apply(mainPose, InteractionHand.MAIN_HAND);
		Vector3f mainOrigin = mainPose.last().pose().transformPosition(new Vector3f(0, 0, 0));
		Vector3f mainUnit = mainPose.last().pose().transformPosition(new Vector3f(1, 0, 0));
		assertEquals(0.25f, mainOrigin.x, 1e-4f);
		assertEquals(-0.15f, mainOrigin.y, 1e-4f);
		assertEquals(0.4f, mainOrigin.z, 1e-4f);
		assertEquals(0.5f, mainUnit.x - mainOrigin.x, 1e-4f, "Scale applied");

		PoseStack offPose = new PoseStack();
		ch.apply(offPose, InteractionHand.OFF_HAND);
		Vector3f offOrigin = offPose.last().pose().transformPosition(new Vector3f(0, 0, 0));
		assertEquals(-0.25f, offOrigin.x, 1e-4f, "Offhand X mirrored");

		ch.mirrorOffhand.set(false);
		PoseStack offUnmirrored = new PoseStack();
		ch.apply(offUnmirrored, InteractionHand.OFF_HAND);
		assertEquals(0.25f, offUnmirrored.last().pose().transformPosition(new Vector3f(0, 0, 0)).x, 1e-4f);

		// HandAnimations swing duration, inertia, and styles
		HandAnimations ha = new HandAnimations();
		ha.speed.set(2.0);
		assertEquals(3, ha.swingDuration(6));
		ha.speed.set(0.5);
		assertEquals(12, ha.swingDuration(6));
		assertEquals(1, ha.swingDuration(0), "Minimum swing duration is 1");
		ha.inertia.set(250.0);
		assertEquals(2.5f, ha.inertiaScale(), 1e-5f);

		ha.style.set("Vanilla");
		PoseStack vanillaPose = new PoseStack();
		assertFalse(ha.applyAttack(vanillaPose, HumanoidArm.RIGHT, 0.5f));
		assertEquals(new Matrix4f(), vanillaPose.last().pose());

		for (String style : List.of("Smooth", "Chop", "Spin")) {
			ha.style.set(style);
			PoseStack p = new PoseStack();
			assertTrue(ha.applyAttack(p, HumanoidArm.RIGHT, 0.5f), style + " overrides attack transform");
			assertNotEquals(new Matrix4f(), p.last().pose(), style + " mutates pose matrix");
		}

		// HitColor wanted ARGB calculation
		HitColor hc = new HitColor();
		assertEquals(HitColor.VANILLA, hc.wanted());
		hc.setEnabled(true);
		hc.color.set(0xFF112233);
		hc.opacity.set(50.0);
		int expectedAlpha = Math.round(0.5f * 255f);
		assertEquals((expectedAlpha << 24) | 0x112233, hc.wanted());
		hc.setEnabled(false);
		assertEquals(HitColor.VANILLA, hc.wanted());
	}

	@Test
	void utilitiesModulesBehavior() {
		NameProtect np = new NameProtect();
		assertEquals("Steve", np.apply("Steve"));
		np.setEnabled(true);
		assertEquals("You", np.apply("Steve"));
		np.alias.set("Player");
		assertEquals("Player", np.apply("Steve"));
		np.alias.set("Hidden");
		assertEquals("Hidden", np.apply("Steve"));

		ChatHelper chat = new ChatHelper();
		assertEquals("[09:05] ", ChatHelper.stamp(LocalTime.of(9, 5, 33), false));
		assertEquals("[09:05:33] ", ChatHelper.stamp(LocalTime.of(9, 5, 33), true));
		Component msg = Component.literal("hello");
		String decorated = chat.decorate(msg).getString();
		assertTrue(decorated.matches("\\[\\d{2}:\\d{2}] hello"), "Decorated with HH:mm: " + decorated);
		chat.format.set("HH:mm:ss");
		String decoratedSec = chat.decorate(msg).getString();
		assertTrue(decoratedSec.matches("\\[\\d{2}:\\d{2}:\\d{2}] hello"), "Decorated with HH:mm:ss: " + decoratedSec);
		chat.timestamps.set(false);
		assertEquals("hello", chat.decorate(msg).getString());
		chat.history.set(1200.0);
		assertEquals(1200, chat.historyLimit());

		Optimization opt = new Optimization();
		opt.unfocusedFps.set(12.0);
		assertEquals(240, opt.limit(240, true), "Focused uses vanilla FPS limit");
		assertEquals(12, opt.limit(240, false), "Unfocused capped to setting");
		assertEquals(5, opt.limit(5, false), "Never raises lower vanilla cap");

		FreeLook fl = new FreeLook();
		fl.turn(100, 100);
		assertEquals(15f, fl.yaw(), 1e-4f);
		assertEquals(15f, fl.pitch(), 1e-4f);
		fl.turn(0, 10000);
		assertEquals(90f, fl.pitch(), 1e-4f, "Pitch clamped at +90");
		fl.turn(0, -20000);
		assertEquals(-90f, fl.pitch(), 1e-4f, "Pitch clamped at -90");

		// CooldownTracker lifecycle
		CooldownTracker.clear();
		Identifier pearl = Identifier.withDefaultNamespace("ender_pearl");
		CooldownTracker.started(pearl, 100);
		List<CooldownTracker.Entry> active = CooldownTracker.active();
		assertEquals(1, active.size());
		assertEquals(pearl, active.getFirst().group());
		assertTrue(active.getFirst().remainingMs(System.currentTimeMillis()) > 0);
		CooldownTracker.ended(pearl);
		assertTrue(CooldownTracker.active().isEmpty());
	}

	@Test
	void fullConfigRoundTripPreservesAll32ModulesSettingsBindsAndHudPositions(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("full_config.json");
		ModuleManager src = registerAllModules();

		// Mutate every single module's enabled state, bind, and every setting to a non-default value
		int bindKey = InputConstants.KEY_A;
		for (Module m : src.getModules()) {
			if (!(m instanceof ClientSettings)) {
				m.toggle();
				m.getBind().set(bindKey++);
			}
			for (Setting<?> s : m.getSettings()) {
				switch (s) {
					case BoolSetting b -> b.toggle();
					case NumberSetting n -> n.setProgress(n.getProgress() > 0.5 ? 0.25 : 0.75);
					case ModeSetting ms -> ms.cycle(true);
					case ColorSetting cs -> cs.set(0xCC44AA88);
					case BindSetting bs -> bs.set(InputConstants.KEY_Z);
					default -> {
					}
				}
			}
		}

		new ConfigManager(src, file).save();

		ModuleManager dst = registerAllModules();
		assertTrue(new ConfigManager(dst, file).load());

		for (Module a : src.getModules()) {
			Module b = dst.get(a.getName());
			assertNotNull(b, "Loaded module " + a.getName());
			assertEquals(a.isEnabled(), b.isEnabled(), "Enabled mismatch: " + a.getName());
			assertEquals(a.getBind().key(), b.getBind().key(), "Bind mismatch: " + a.getName());
			for (Setting<?> sa : a.getSettings()) {
				Setting<?> sb = b.getSetting(sa.getName());
				assertNotNull(sb);
				assertEquals(sa.toJson(), sb.toJson(), "Setting mismatch: " + a.getName() + "." + sa.getName());
			}
		}
	}
}
