package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.utilities.ArmorAlert;
import dev.angelicleader.visual.modules.utilities.ChatAlerts;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.FreeLook;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import dev.angelicleader.visual.modules.utilities.ToggleSprint;
import dev.angelicleader.visual.modules.utilities.WindowTitle;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.CustomFov;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.CustomHitboxes;
import dev.angelicleader.visual.modules.visuals.DeathMarker;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.HitColor;
import dev.angelicleader.visual.modules.visuals.HitMarker;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import dev.angelicleader.visual.modules.visuals.KillEffects;
import dev.angelicleader.visual.modules.visuals.LowShield;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import dev.angelicleader.visual.modules.visuals.ScreenEffects;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import dev.angelicleader.visual.modules.visuals.Zoom;
import dev.angelicleader.visual.modules.visuals.ZoomMath;
import dev.angelicleader.visual.setting.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CloudStatus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Batch B settings expansion across 26 Visuals + 11 Utilities modules. */
class SettingsExpansionBTest {

	private static ModuleManager registerBatchB() {
		ModuleManager mm = new ModuleManager();
		// 26 Visuals
		mm.register(new Crosshair());
		mm.register(new FullBright());
		mm.register(new Zoom());
		mm.register(new Atmosphere());
		mm.register(new CustomFog());
		mm.register(new NoFluid());
		mm.register(new AspectRatio());
		mm.register(new RenderTweaks());
		mm.register(new CustomHand());
		mm.register(new HandAnimations());
		mm.register(new SelfNametag());
		mm.register(new HitColor());
		mm.register(new CameraTweaks());
		mm.register(new CustomFov());
		mm.register(new ScreenEffects());
		mm.register(new HitMarker());
		mm.register(new KillEffects());
		mm.register(new DeathMarker());
		mm.register(new LowShield());
		mm.register(new SkyColor());
		mm.register(new CloudTweaks());
		mm.register(new SmoothCamera());
		mm.register(new EntityScale());
		mm.register(new FlatItems());
		mm.register(new ItemSway());
		mm.register(new CustomHitboxes());
		// 11 Utilities
		mm.register(new NameProtect());
		mm.register(new ChatHelper());
		mm.register(new Optimization());
		mm.register(new HideToasts());
		mm.register(new FreeLook());
		mm.register(new ArmorAlert());
		mm.register(new ToggleSprint());
		mm.register(new WindowTitle());
		mm.register(new SoundMuffler());
		mm.register(new ScreenshotPlus());
		mm.register(new ChatAlerts());
		return mm;
	}

	@Test
	void all37ModulesHaveRichUniqueSettings() {
		ModuleManager mm = registerBatchB();
		assertEquals(37, mm.getModules().size());

		for (Module m : mm.getModules()) {
			assertTrue(m.getSettings().size() >= 6,
					"Expected at least 6 settings in " + m.getName() + ", got " + m.getSettings().size());
			Set<String> seen = new HashSet<>();
			for (Setting<?> s : m.getSettings()) {
				assertFalse(s.getName().isBlank(), "Blank setting name in " + m.getName());
				assertTrue(seen.add(s.getName().toLowerCase()),
						"Duplicate setting '" + s.getName() + "' in " + m.getName());
				assertNotNull(s.get(), "Null default in " + m.getName() + "." + s.getName());
			}
		}
	}

	@Test
	void visibleWhenPredicatesToggleCleanly() {
		Crosshair ch = new Crosshair();
		assertTrue(ch.getSetting("Length").isVisible());
		assertFalse(ch.spreadAmount.isVisible());
		ch.dynamicSpread.set(true);
		assertTrue(ch.spreadAmount.isVisible());
		ch.style.set("Dot");
		assertFalse(ch.getSetting("Length").isVisible());
		assertFalse(ch.spreadAmount.isVisible());
		assertTrue(ch.dotSize.isVisible());

		FullBright fb = new FullBright();
		assertFalse(fb.gammaBoost.isVisible());
		fb.mode.set("Gamma");
		assertTrue(fb.gammaBoost.isVisible());
		assertFalse(fb.darkThreshold.isVisible());
		fb.onlyInDarkness.set(true);
		assertTrue(fb.darkThreshold.isVisible());
		assertFalse(fb.fadeSpeed.isVisible());
		fb.smoothFade.set(true);
		assertTrue(fb.fadeSpeed.isVisible());

		Zoom z = new Zoom();
		assertTrue(z.scrollStep.isVisible());
		assertFalse(z.mouseSmoothing.isVisible());
		z.smoothMouse.set(true);
		assertTrue(z.mouseSmoothing.isVisible());
		z.scroll.set(false);
		assertFalse(z.scrollStep.isVisible());
		assertFalse(z.minZoom.isVisible());

		Atmosphere atm = new Atmosphere();
		assertTrue(atm.timePreset.isVisible());
		assertTrue(atm.time.isVisible());
		atm.timePreset.set("Midnight");
		assertFalse(atm.time.isVisible());
		atm.timeMode.set("Cycle");
		assertTrue(atm.reverseCycle.isVisible());
		assertTrue(atm.pauseCycleInGui.isVisible());
		assertFalse(atm.moonPhase.isVisible());
		atm.lockMoonPhase.set(true);
		assertTrue(atm.moonPhase.isVisible());

		CustomFog cf = new CustomFog();
		assertFalse(cf.secondColor.isVisible());
		cf.colorMode.set("Gradient");
		assertTrue(cf.secondColor.isVisible());
		assertTrue(cf.colorSpeed.isVisible());

		CustomHand hand = new CustomHand();
		assertFalse(hand.offX.isVisible());
		hand.separateOffhand.set(true);
		assertTrue(hand.offX.isVisible());
		assertTrue(hand.offScale.isVisible());

		SkyColor sky = new SkyColor();
		assertFalse(sky.secondColor.isVisible());
		sky.mode.set("Gradient");
		assertTrue(sky.secondColor.isVisible());
		sky.mode.set("Custom");
		assertFalse(sky.nightColor.isVisible());
		sky.customNightSky.set(true);
		assertTrue(sky.nightColor.isVisible());

		CloudTweaks clouds = new CloudTweaks();
		assertTrue(clouds.heightOffset.isVisible());
		assertFalse(clouds.fixedHeight.isVisible());
		clouds.absoluteHeight.set(true);
		assertFalse(clouds.heightOffset.isVisible());
		assertTrue(clouds.fixedHeight.isVisible());

		NameProtect np = new NameProtect();
		assertTrue(np.alias.isVisible());
		np.maskStyle.set("Asterisks");
		assertFalse(np.alias.isVisible());
		assertFalse(np.caseInsensitive.isVisible());
		np.protectChat.set(true);
		assertTrue(np.caseInsensitive.isVisible());

		HideToasts ht = new HideToasts();
		assertTrue(ht.advancements.isVisible());
		ht.hideAll.set(true);
		assertFalse(ht.advancements.isVisible());
		assertFalse(ht.durationScale.isVisible());
	}

	@Test
	void group1VisualHelpersWorkCorrectly() {
		// Crosshair
		assertEquals(2.5f, Crosshair.effectiveGap(2.5f, 0.2f, false, 4.0f), 1e-5f);
		assertEquals(5.7f, Crosshair.effectiveGap(2.5f, 0.2f, true, 4.0f), 1e-5f);
		Crosshair ch = new Crosshair();
		ch.targetHighlight.set(true);
		ch.targetColor.set(0xFFFF1122);
		assertEquals(0xFFFF1122, ch.resolveColor(0xFF00FF00, true));
		assertEquals(0xFF00FF00, ch.resolveColor(0xFF00FF00, false));

		// FullBright
		assertEquals(0.0f, FullBright.targetFactor(100f, true, 12, 7, false, true), 1e-5f);
		assertEquals(1.0f, FullBright.targetFactor(100f, true, 5, 7, false, true), 1e-5f);
		assertEquals(0.25f, FullBright.targetFactor(100f, false, 15, 7, true, false), 1e-5f);
		float faded = FullBright.stepFade(0.0f, 1.0f, 0.1, true, 10.0);
		assertTrue(faded > 0.5f && faded < 1.0f);

		// Zoom
		assertEquals(4.0 * 1.25, ZoomMath.scroll(4.0, 1.0, 1.25, 1.1, 50.0), 1e-9);
		assertTrue(Zoom.nextToggleZoom(false, true, false));
		assertTrue(Zoom.nextToggleZoom(true, true, true));
		assertFalse(Zoom.nextToggleZoom(true, true, false));
		Zoom z = new Zoom();
		z.setEnabled(true);
		z.smooth.set(false);
		z.setForced(true);
		z.applyFov(70f);
		z.sensitivityMultiplier.set(50.0);
		assertEquals(0.125, z.sensitivityScale(), 1e-6);
		z.hideHand.set(true);
		assertTrue(z.shouldHideHand());
		z.smoothMouse.set(true);
		double[] smoothed = z.filterMouse(40.0, -20.0, 0.016);
		assertTrue(smoothed[0] > 0 && smoothed[0] < 40.0);
		assertTrue(smoothed[1] < 0 && smoothed[1] > -20.0);

		// Atmosphere
		Atmosphere atm = new Atmosphere();
		atm.timePreset.set("Midnight");
		assertEquals(18000L, atm.resolvedFixedTime());
		atm.lockMoonPhase.set(true);
		atm.moonPhase.set(3.0);
		assertEquals(3 * 24000L + 18000L, atm.mapClock(500L));
		atm.weather.set("Thunder");
		atm.thunderStrength.set(45.0);
		assertEquals(0.45f, atm.thunderLevel(), 1e-5f);
		atm.forceDryBiomes.set(false);
		assertEquals(Biome.Precipitation.NONE, atm.precipitation(Biome.Precipitation.NONE));
		assertEquals(Biome.Precipitation.RAIN, atm.precipitation(Biome.Precipitation.RAIN));

		// CustomFog & NoFluid
		CustomFog cf = new CustomFog();
		cf.affectNether.set(false);
		assertTrue(cf.affectsDimension("minecraft:overworld"));
		assertFalse(cf.affectsDimension("minecraft:the_nether"));
		assertTrue(cf.affectsDimension("minecraft:the_end"));
		cf.colorMode.set("Accent");
		assertEquals(0xFF123456, cf.resolveColor(0L, 0xFF123456));

		NoFluid nf = new NoFluid();
		assertTrue(nf.affects(FogType.POWDER_SNOW));
		nf.powderSnow.set(false);
		assertFalse(nf.affects(FogType.POWDER_SNOW));
		nf.lavaDistance.set(48.0);
		assertEquals(48.0f, nf.visibilityFor(FogType.LAVA), 1e-5f);

		// AspectRatio & RenderTweaks & CustomHand & HandAnimations & SelfNametag & HitColor
		AspectRatio ar = new AspectRatio();
		ar.preset.set("16:9");
		assertEquals(16f / 9f, ar.ratio(), 1e-4f);
		ar.preset.set("1:1");
		ar.strength.set(50.0);
		assertEquals(1.5f, ar.effectiveRatio(2.0f), 1e-4f);
		ar.fovCompensation.set(-10.0);
		assertEquals(60f, ar.adjustedFov(70f), 1e-4f);

		RenderTweaks rt = new RenderTweaks();
		rt.fireScale.set(75.0);
		assertEquals(0.75f, rt.fireScaleFactor(), 1e-5f);
		rt.portalOverlay.set(false);
		assertFalse(rt.hidePortal());
		assertTrue(rt.hideNausea());

		CustomHand chHand = new CustomHand();
		chHand.hideOffhand.set(true);
		assertTrue(chHand.shouldSkipHand(InteractionHand.OFF_HAND, false));
		assertFalse(chHand.shouldSkipHand(InteractionHand.MAIN_HAND, false));
		chHand.hideEmptyHand.set(true);
		assertTrue(chHand.shouldSkipHand(InteractionHand.MAIN_HAND, true));

		HandAnimations ha = new HandAnimations();
		ha.equipDipScale.set(50.0);
		assertEquals(0.4f, ha.adjustEquipDip(0.8f), 1e-5f);
		ha.noEquipDip.set(true);
		assertEquals(0.0f, ha.adjustEquipDip(0.8f), 1e-5f);

		SelfNametag sn = new SelfNametag();
		assertTrue(sn.shouldShow(false, false, false, false, false, false, false, 16.0));
		sn.perspective.set("Front Only");
		assertFalse(sn.shouldShow(false, false, false, false, false, false, false, 16.0));
		assertTrue(sn.shouldShow(false, true, false, false, false, false, false, 16.0));
		sn.showWhileSneaking.set(false);
		assertFalse(sn.shouldShow(false, true, false, false, true, false, false, 16.0));
		sn.showWhileInvisible.set(true);
		assertTrue(sn.shouldShow(false, true, false, true, false, false, false, 16.0));

		HitColor hc = new HitColor();
		hc.setEnabled(true);
		hc.mode.set("Accent");
		hc.opacity.set(100.0);
		assertEquals(0xFF112233, hc.wantedAt(0L, 0xFF112233));
		hc.mode.set("Rainbow");
		assertNotEquals(hc.wantedAt(0L, 0), hc.wantedAt(2000L, 0));
	}

	@Test
	void group2And3VisualHelpersWorkCorrectly() {
		// CameraTweaks
		CameraTweaks ct = new CameraTweaks();
		ct.distance.set(5.0);
		ct.separateFront.set(true);
		ct.frontDistance.set(3.0);
		ct.ridingMultiplier.set(1.5);
		assertEquals(5.0f, ct.desiredDistance(false, false), 1e-5f);
		assertEquals(3.0f, ct.desiredDistance(true, false), 1e-5f);
		assertEquals(7.5f, ct.desiredDistance(false, true), 1e-5f);
		ct.sneakNoClip.set(true);
		assertFalse(ct.isNoClip(false));
		assertTrue(ct.isNoClip(true));
		float stepped = CameraTweaks.stepDistance(2.0f, 6.0f, 0.1, 10.0);
		assertTrue(stepped > 2.0f && stepped < 6.0f);

		// CustomFov extended
		assertEquals(1.2f, CustomFov.computeModifier(true, true, 2.0f, 1.0f, false, true, 1.0f, 0, 1.0f, 100f), 1e-5f);
		assertEquals(0.7f, CustomFov.computeModifier(false, true, 1.0f, 1.0f, true, true, 2.0f, 20, 1.0f, 100f), 1e-5f);

		// ScreenEffects pulse speed
		float pFast = ScreenEffects.heartbeatPulse(0.08, 0.5f, 2.0);
		assertTrue(pFast >= 0.0f && pFast <= 1.0f);

		// HitMarker
		assertEquals(6.0f, HitMarker.expandOffset(200L, 200L, 6.0f), 1e-5f);
		HitMarker hm = new HitMarker();
		hm.trigger(1000L, true);
		assertTrue(hm.lastHitCrit());

		// DeathMarker
		DeathMarker.Marker dm = new DeathMarker.Marker(10, 64, -20, "minecraft:overworld");
		assertTrue(DeathMarker.formatWithDistance(dm, 123.4).endsWith("123m away"));

		// LowShield
		LowShield ls = new LowShield();
		ls.hideWhenIdle.set(true);
		assertTrue(ls.shouldHide(InteractionHand.OFF_HAND, false));
		assertFalse(ls.shouldHide(InteractionHand.OFF_HAND, true));
		assertTrue(LowShield.exitedCooldown(true, false));
		assertFalse(LowShield.exitedCooldown(false, false));

		// SkyColor Gradient & Night sky
		SkyColor sky = new SkyColor();
		sky.mode.set("Custom");
		sky.color.set(0xFFFF0000);
		sky.customNightSky.set(true);
		sky.nightColor.set(0xFF0000FF);
		float[] midNight = sky.computeRgb(0f, 0f, 0f, 0L, 0.5f);
		assertEquals(0.5f, midNight[0], 0.02f);
		assertEquals(0.5f, midNight[2], 0.02f);
		sky.mode.set("Gradient");
		sky.secondColor.set(0xFF00FF00);
		assertNotEquals(sky.computeRgb(0, 0, 0, 0L)[1], sky.computeRgb(0, 0, 0, 2600L)[1], 0.05f);

		// CloudTweaks
		CloudTweaks clouds = new CloudTweaks();
		clouds.cloudStyle.set("Fast");
		assertEquals(CloudStatus.FAST, clouds.adjustStatus(CloudStatus.FANCY));
		clouds.absoluteHeight.set(true);
		clouds.fixedHeight.set(240.0);
		assertEquals(240.0f, clouds.adjustHeight(192.0f), 1e-5f);
		clouds.rangeScale.set(150.0);
		assertEquals(18, clouds.adjustRange(12));
		clouds.driftSpeed.set(0.0);
		assertEquals(0L, clouds.adjustGameTime(5000L));

		// SmoothCamera axis filter
		SmoothCamera sc = new SmoothCamera();
		sc.axisMode.set("Horizontal Only");
		double[] horizOnly = sc.filter(50.0, -30.0, 0.016);
		assertTrue(horizOnly[0] > 0.0 && horizOnly[0] < 50.0);
		assertEquals(-30.0, horizOnly[1], 1e-9);

		// EntityScale
		EntityScale es = new EntityScale();
		es.targetMode.set("Hostiles");
		assertTrue(es.matchesTarget(false, false, true, false));
		assertFalse(es.matchesTarget(false, false, false, false));
		es.targetMode.set("Players");
		es.includeSelf.set(false);
		assertFalse(es.matchesTarget(true, true, false, false));
		assertTrue(es.matchesTarget(false, true, false, false));
		es.includeSelf.set(true);
		es.separateSelf.set(true);
		es.selfScale.set(0.65);
		assertEquals(0.65f, es.scaleFactorFor(true, false, 0L), 1e-5f);

		// FlatItems
		FlatItems fi = new FlatItems();
		fi.reverseSpin.set(true);
		fi.spinSpeed.set(2.0);
		fi.syncSpin.set(true);
		assertEquals(-2.0f, fi.computeSpin(20.0f, 5.0f), 1e-5f);
		fi.layFlat.set(true);
		fi.staticWhenFlat.set(true);
		assertEquals(0.0f, fi.computeSpin(40.0f, 5.0f), 1e-5f);
	}

	@Test
	void group4UtilityHelpersWorkCorrectly() {
		// NameProtect
		NameProtect np = new NameProtect();
		np.setEnabled(true);
		np.maskStyle.set("Asterisks");
		assertEquals("*****", np.apply("Steve"));
		np.maskStyle.set("Initials");
		np.wrapBrackets.set(true);
		assertEquals("[S***]", np.apply("Steve"));
		np.protectChat.set(true);
		assertEquals("Hello [S***]!", np.scrubText("Hello steve!", "Steve"));

		// ChatHelper
		ChatHelper ch = new ChatHelper();
		ch.format.set("12h");
		ch.bracketStyle.set("Round");
		assertEquals("(01:05 PM) ", ch.formatStamp(LocalTime.of(13, 5, 9)));
		assertEquals(ChatFormatting.GOLD, ChatHelper.resolveColor("Gold"));

		// Optimization
		Optimization opt = new Optimization();
		opt.limitMinimized.set(true);
		opt.minimizedFps.set(5.0);
		opt.limitInMenu.set(true);
		opt.menuFps.set(45.0);
		opt.limitWhenIdle.set(true);
		opt.idleFps.set(25.0);
		assertEquals(5, opt.limit(240, false, true, false, false));
		assertEquals(45, opt.limit(240, true, false, true, false));
		assertEquals(25, opt.limit(240, true, false, false, true));

		// HideToasts
		HideToasts ht = new HideToasts();
		ht.nowPlaying.set(true);
		assertTrue(ht.hidesNowPlaying());
		ht.durationScale.set(50.0);
		assertEquals(0.5, ht.durationMultiplier(), 1e-6);

		// FreeLook
		FreeLook fl = new FreeLook();
		fl.sensitivity.set(200.0);
		fl.invertYaw.set(true);
		fl.minPitch.set(-45.0);
		fl.maxPitch.set(45.0);
		fl.turn(10.0, 500.0);
		assertEquals(-3.0f, fl.yaw(), 1e-5f);
		assertEquals(45.0f, fl.pitch(), 1e-5f);

		// ArmorAlert
		ArmorAlert aa = new ArmorAlert();
		aa.checkElytra.set(false);
		assertTrue(aa.isSlotMonitored(1, false));
		assertFalse(aa.isSlotMonitored(1, true));
		aa.showExactPoints.set(false);
		assertEquals("Helmet at 15%", aa.formatDetail("Helmet", 15.0f, 30, 200));

		// ToggleSprint
		ToggleSprint ts = new ToggleSprint();
		ts.sprintInWater.set(false);
		assertFalse(ts.shouldAutoSprint(true, false, false, true, false));
		assertTrue(ts.shouldAutoSprint(true, false, false, false, false));

		// WindowTitle
		WindowTitle wt = new WindowTitle();
		wt.separator.set("Dash ( - )");
		assertEquals(" - ", wt.resolvedSeparator());
		assertEquals("Visual - 144 FPS - XYZ 10 64 -5 - Overworld - 7 Modules - Survival",
				WindowTitle.formatExtendedTitle("Visual", " - ", true, 144, false, null, false, null,
						true, "XYZ 10 64 -5", true, "Overworld", true, 7, true, "Survival"));

		// SoundMuffler
		SoundMuffler sm = new SoundMuffler();
		sm.footsteps.set(true);
		sm.pistonsAnvils.set(true);
		sm.farmAnimals.set(true);
		sm.volume.set(20.0);
		sm.globalScale.set(50.0);
		assertEquals(0.1f, sm.volumeMultiplier("block.stone.step", false), 1e-5f);
		assertEquals(0.1f, sm.volumeMultiplier("block.piston.extend", false), 1e-5f);
		assertEquals(0.1f, sm.volumeMultiplier("entity.cow.ambient", false), 1e-5f);
		assertEquals(0.5f, sm.volumeMultiplier("ui.button.click", false), 1e-5f);

		// ScreenshotPlus
		ScreenshotPlus sp = new ScreenshotPlus();
		sp.compactLabel.set(true);
		sp.showResolution.set(true);
		assertEquals("2026-12-07_10.00.00 (1920x1080)", sp.formatToastBody("2026-12-07_10.00.00.png", 1920, 1080));

		// ChatAlerts
		ChatAlerts ca = new ChatAlerts();
		ca.matchDeathMessages.set(true);
		ca.matchTradeAuction.set(true);
		assertEquals("Death", ca.evaluate("Alex was slain by Zombie", "Steve", null, 10_000L));
		assertEquals("Trade", ca.evaluate("[Auction] You were outbid on Diamond", "Steve", null, 20_000L));
	}

	@Test
	void configManagerRoundTripsAll37ExpandedModules(@TempDir Path tempDir) {
		ModuleManager src = registerBatchB();
		src.get(Crosshair.class).style.set("T-Shape");
		src.get(Crosshair.class).dynamicSpread.set(true);
		src.get(Crosshair.class).spreadAmount.set(5.5);
		src.get(FullBright.class).mode.set("Both");
		src.get(FullBright.class).gammaBoost.set(2.5);
		src.get(Zoom.class).activation.set("Toggle");
		src.get(Zoom.class).hideHand.set(true);
		src.get(Atmosphere.class).timePreset.set("Sunset");
		src.get(Atmosphere.class).lockMoonPhase.set(true);
		src.get(Atmosphere.class).moonPhase.set(5.0);
		src.get(CustomFog.class).colorMode.set("Gradient");
		src.get(CustomFog.class).affectNether.set(false);
		src.get(NoFluid.class).lavaDistance.set(128.0);
		src.get(AspectRatio.class).preset.set("21:9");
		src.get(AspectRatio.class).fovCompensation.set(8.0);
		src.get(RenderTweaks.class).fireScale.set(70.0);
		src.get(RenderTweaks.class).portalOverlay.set(false);
		src.get(CustomHand.class).rotZ.set(25.0);
		src.get(CustomHand.class).separateOffhand.set(true);
		src.get(CustomHand.class).offScale.set(0.75);
		src.get(HandAnimations.class).style.set("Slide");
		src.get(HandAnimations.class).noEquipDip.set(true);
		src.get(SelfNametag.class).perspective.set("Back Only");
		src.get(SelfNametag.class).showWhileInvisible.set(true);
		src.get(HitColor.class).mode.set("Pulse");
		src.get(HitColor.class).brightFlash.set(true);
		src.get(CameraTweaks.class).offsetX.set(0.6);
		src.get(CameraTweaks.class).smoothTransition.set(true);
		src.get(CustomFov.class).sprintStrength.set(140.0);
		src.get(CustomFov.class).slownessFov.set(false);
		src.get(ScreenEffects.class).speedLineCount.set(36.0);
		src.get(ScreenEffects.class).barOpacity.set(75.0);
		src.get(HitMarker.class).shape.set("Diamond");
		src.get(HitMarker.class).critScale.set(1.5);
		src.get(KillEffects.class).rainbow.set(true);
		src.get(KillEffects.class).particleCount.set(32.0);
		src.get(DeathMarker.class).showRing.set(false);
		src.get(DeathMarker.class).beamHeight.set(240.0);
		src.get(LowShield.class).hideWhenIdle.set(true);
		src.get(LowShield.class).readyAlert.set(true);
		src.get(SkyColor.class).mode.set("Gradient");
		src.get(SkyColor.class).daytimeStars.set(true);
		src.get(CloudTweaks.class).cloudStyle.set("Fast");
		src.get(CloudTweaks.class).driftSpeed.set(2.5);
		src.get(SmoothCamera.class).axisMode.set("Horizontal Only");
		src.get(EntityScale.class).targetMode.set("Hostiles");
		src.get(EntityScale.class).breathingPulse.set(true);
		src.get(FlatItems.class).reverseSpin.set(true);
		src.get(FlatItems.class).flatTilt.set(60.0);
		src.get(ItemSway.class).idleBreathing.set(true);
		src.get(CustomHitboxes.class).lookLength.set(4.5);
		src.get(CustomHitboxes.class).showVelocity.set(true);
		src.get(NameProtect.class).maskStyle.set("Initials");
		src.get(NameProtect.class).protectChat.set(true);
		src.get(ChatHelper.class).bracketStyle.set("Angle");
		src.get(ChatHelper.class).highlightMentions.set(true);
		src.get(Optimization.class).limitInMenu.set(true);
		src.get(Optimization.class).menuFps.set(50.0);
		src.get(HideToasts.class).nowPlaying.set(true);
		src.get(HideToasts.class).durationScale.set(60.0);
		src.get(FreeLook.class).activation.set("Toggle");
		src.get(FreeLook.class).sensitivity.set(130.0);
		src.get(ArmorAlert.class).criticalThreshold.set(8.0);
		src.get(ArmorAlert.class).checkHelmet.set(false);
		src.get(ToggleSprint.class).sprintInWater.set(false);
		src.get(ToggleSprint.class).statusToast.set(true);
		src.get(WindowTitle.class).separator.set("Bullet ( • )");
		src.get(WindowTitle.class).showCoords.set(true);
		src.get(SoundMuffler.class).globalScale.set(80.0);
		src.get(SoundMuffler.class).footsteps.set(true);
		src.get(ScreenshotPlus.class).showResolution.set(true);
		src.get(ScreenshotPlus.class).copyFilename.set(true);
		src.get(ChatAlerts.class).matchDeathMessages.set(true);
		src.get(ChatAlerts.class).onlyWhenUnfocused.set(true);

		ConfigManager saver = new ConfigManager(src, tempDir.resolve("batch-b.json"));
		JsonObject json = saver.toJson();

		ModuleManager dst = registerBatchB();
		ConfigManager loader = new ConfigManager(dst, tempDir.resolve("batch-b.json"));
		assertEquals(0, loader.fromJson(json));

		assertEquals("T-Shape", dst.get(Crosshair.class).style.get());
		assertEquals(5.5, dst.get(Crosshair.class).spreadAmount.get(), 1e-6);
		assertEquals("Both", dst.get(FullBright.class).mode.get());
		assertEquals("Toggle", dst.get(Zoom.class).activation.get());
		assertTrue(dst.get(Zoom.class).hideHand.isEnabled());
		assertEquals("Sunset", dst.get(Atmosphere.class).timePreset.get());
		assertEquals(5, dst.get(Atmosphere.class).moonPhase.intValue());
		assertEquals("Gradient", dst.get(CustomFog.class).colorMode.get());
		assertFalse(dst.get(CustomFog.class).affectNether.isEnabled());
		assertEquals(128.0, dst.get(NoFluid.class).lavaDistance.get(), 1e-6);
		assertEquals("21:9", dst.get(AspectRatio.class).preset.get());
		assertEquals(70.0, dst.get(RenderTweaks.class).fireScale.get(), 1e-6);
		assertEquals(25.0, dst.get(CustomHand.class).rotZ.get(), 1e-6);
		assertEquals("Slide", dst.get(HandAnimations.class).style.get());
		assertEquals("Back Only", dst.get(SelfNametag.class).perspective.get());
		assertEquals("Pulse", dst.get(HitColor.class).mode.get());
		assertEquals(0.6, dst.get(CameraTweaks.class).offsetX.get(), 1e-6);
		assertEquals(140.0, dst.get(CustomFov.class).sprintStrength.get(), 1e-6);
		assertEquals(36, dst.get(ScreenEffects.class).speedLineCount.intValue());
		assertEquals("Diamond", dst.get(HitMarker.class).shape.get());
		assertTrue(dst.get(KillEffects.class).rainbow.isEnabled());
		assertFalse(dst.get(DeathMarker.class).showRing.isEnabled());
		assertTrue(dst.get(LowShield.class).hideWhenIdle.isEnabled());
		assertTrue(dst.get(SkyColor.class).daytimeStars.isEnabled());
		assertEquals("Fast", dst.get(CloudTweaks.class).cloudStyle.get());
		assertEquals("Horizontal Only", dst.get(SmoothCamera.class).axisMode.get());
		assertTrue(dst.get(EntityScale.class).breathingPulse.isEnabled());
		assertEquals(60.0, dst.get(FlatItems.class).flatTilt.get(), 1e-6);
		assertTrue(dst.get(ItemSway.class).idleBreathing.isEnabled());
		assertEquals(4.5, dst.get(CustomHitboxes.class).lookLength.get(), 1e-6);
		assertEquals("Initials", dst.get(NameProtect.class).maskStyle.get());
		assertEquals("Angle", dst.get(ChatHelper.class).bracketStyle.get());
		assertEquals(50, dst.get(Optimization.class).menuFps.intValue());
		assertTrue(dst.get(HideToasts.class).nowPlaying.isEnabled());
		assertEquals("Toggle", dst.get(FreeLook.class).activation.get());
		assertEquals(8, dst.get(ArmorAlert.class).criticalThreshold.intValue());
		assertFalse(dst.get(ToggleSprint.class).sprintInWater.isEnabled());
		assertEquals("Bullet ( • )", dst.get(WindowTitle.class).separator.get());
		assertEquals(80.0, dst.get(SoundMuffler.class).globalScale.get(), 1e-6);
		assertTrue(dst.get(ScreenshotPlus.class).copyFilename.isEnabled());
		assertTrue(dst.get(ChatAlerts.class).onlyWhenUnfocused.isEnabled());
	}
}
