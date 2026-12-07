package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualModules;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.Breadcrumbs;
import dev.angelicleader.visual.modules.visuals.BreakHighlight;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.ChunkBorders;
import dev.angelicleader.visual.modules.visuals.DamagePopups;
import dev.angelicleader.visual.modules.visuals.EnergyCape;
import dev.angelicleader.visual.modules.visuals.FireAura;
import dev.angelicleader.visual.modules.visuals.Footsteps;
import dev.angelicleader.visual.modules.visuals.Halo;
import dev.angelicleader.visual.modules.visuals.HitParticles;
import dev.angelicleader.visual.modules.visuals.ItemGlow;
import dev.angelicleader.visual.modules.visuals.JumpCircles;
import dev.angelicleader.visual.modules.visuals.LightOverlay;
import dev.angelicleader.visual.modules.visuals.OrbitGems;
import dev.angelicleader.visual.modules.visuals.OrbitRings;
import dev.angelicleader.visual.modules.visuals.PearlTrajectory;
import dev.angelicleader.visual.modules.visuals.SwingArc;
import dev.angelicleader.visual.modules.visuals.TargetEsp;
import dev.angelicleader.visual.modules.visuals.Trails;
import dev.angelicleader.visual.modules.visuals.Waypoints;
import dev.angelicleader.visual.modules.visuals.Wings;
import dev.angelicleader.visual.modules.visuals.WorldParticles;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.setting.Setting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for Batch A settings expansion across all 23 3D Visuals & World FX modules. */
class SettingsExpansionATest {

	private static final List<Class<? extends Module>> BATCH_A_MODULES = List.of(
			JumpCircles.class,
			TargetEsp.class,
			Halo.class,
			Wings.class,
			HitParticles.class,
			WorldParticles.class,
			Footsteps.class,
			PearlTrajectory.class,
			DamagePopups.class,
			OrbitRings.class,
			Breadcrumbs.class,
			SwingArc.class,
			FireAura.class,
			EnergyCape.class,
			BreakHighlight.class,
			Waypoints.class,
			ChunkBorders.class,
			LightOverlay.class,
			ItemGlow.class,
			OrbitGems.class,
			ChinaHat.class,
			Trails.class,
			BlockOverlay.class
	);

	private static ModuleManager registerAll() {
		ModuleManager mm = new ModuleManager();
		VisualModules.registerAll(mm);
		return mm;
	}

	@Test
	void all23ModulesHaveExpandedValidSettingsWithCleanBoundsAndDefaults() {
		ModuleManager mm = registerAll();
		assertEquals(23, BATCH_A_MODULES.size());

		int totalSettings = 0;
		for (Class<? extends Module> type : BATCH_A_MODULES) {
			Module mod = mm.get(type);
			assertNotNull(mod, "Module not registered: " + type.getSimpleName());
			assertEquals(Category.VISUALS, mod.getCategory(), type.getSimpleName() + " must be in VISUALS");
			assertFalse(mod.isEnabled(), type.getSimpleName() + " must default to disabled");

			List<Setting<?>> settings = mod.getSettings();
			assertTrue(settings.size() >= 12 && settings.size() <= 14,
					type.getSimpleName() + " expected 12..14 settings, got " + settings.size());
			totalSettings += settings.size();

			Set<String> seenNames = new HashSet<>();
			for (Setting<?> s : settings) {
				assertNotNull(s.getName());
				assertFalse(s.getName().isBlank(), "Blank setting name in " + type.getSimpleName());
				assertTrue(seenNames.add(s.getName().toLowerCase()),
						"Duplicate setting name '" + s.getName() + "' in " + type.getSimpleName());
				assertNotNull(s.get(), "Null value for " + s.getName() + " in " + type.getSimpleName());
				assertNotNull(s.getDefault(), "Null default for " + s.getName() + " in " + type.getSimpleName());

				if (s instanceof NumberSetting ns) {
					double initial = ns.get();
					assertTrue(ns.getMin() < ns.getMax(), "Invalid range for " + type.getSimpleName() + "." + ns.getName());
					assertTrue(ns.getStep() > 0, "Invalid step for " + type.getSimpleName() + "." + ns.getName());
					assertTrue(initial >= ns.getMin() - 1e-9 && initial <= ns.getMax() + 1e-9,
							"Default out of range for " + type.getSimpleName() + "." + ns.getName());
					assertTrue(Math.abs(initial - ns.getDefault()) <= ns.getStep() + 1e-6,
							"Initial value diverges from default for " + type.getSimpleName() + "." + ns.getName());
					// Verify clamping and reset
					ns.set(ns.getMax() + 999.0);
					assertTrue(ns.get() <= ns.getMax() + 1e-6 && ns.get() >= ns.getMax() - ns.getStep() - 1e-6,
							"Max clamp failed for " + type.getSimpleName() + "." + ns.getName());
					ns.set(ns.getMin() - 999.0);
					assertEquals(ns.getMin(), ns.get(), 1e-6);
					ns.reset();
					assertEquals(initial, ns.get(), 1e-6);
				} else if (s instanceof ModeSetting ms) {
					assertEquals(ms.getDefault(), ms.get());
					assertFalse(ms.getModes().isEmpty(), "Empty modes for " + type.getSimpleName() + "." + ms.getName());
					assertTrue(ms.getModes().contains(ms.get()),
							"Default mode not in list for " + type.getSimpleName() + "." + ms.getName());
				} else if (s instanceof ColorSetting cs) {
					assertEquals(cs.getDefault(), cs.get());
					assertNotNull(ColorSetting.parseHex(ColorSetting.toHex(cs.argb())));
				} else if (s instanceof BoolSetting bs) {
					assertEquals(bs.getDefault(), bs.get());
					boolean def = bs.isEnabled();
					boolean oneShotAction = mod instanceof Waypoints
							&& (bs == ((Waypoints) mod).addHereAction || bs == ((Waypoints) mod).removeNearestAction);
					bs.toggle();
					if (oneShotAction) {
						assertFalse(bs.isEnabled(), "Waypoints action setting should auto-reset to false");
					} else {
						assertEquals(!def, bs.isEnabled());
					}
					bs.reset();
					assertEquals(def, bs.isEnabled());
				}
			}
		}
		assertTrue(totalSettings >= 300, "Expected at least 300 total settings across 23 modules, got " + totalSettings);
	}

	@Test
	void visibleWhenPredicatesHideAndRevealConditionalSettingsCleanly() {
		ModuleManager mm = registerAll();

		// JumpCircles: rainbow toggles accent/first/second vs rainbowSpeed
		JumpCircles jc = mm.get(JumpCircles.class);
		assertFalse(jc.rainbowSpeed.isVisible());
		assertTrue(jc.useAccent.isVisible());
		assertFalse(jc.first.isVisible());
		assertTrue(jc.second.isVisible());
		jc.useAccent.set(false);
		assertTrue(jc.first.isVisible());
		jc.rainbow.set(true);
		assertTrue(jc.rainbowSpeed.isVisible());
		assertFalse(jc.useAccent.isVisible());
		assertFalse(jc.first.isVisible());
		assertFalse(jc.second.isVisible());

		// TargetEsp: mode-specific controls show only for active mode
		TargetEsp te = mm.get(TargetEsp.class);
		assertTrue(te.jelloThickness.isVisible());
		assertFalse(te.ghostCount.isVisible());
		assertFalse(te.ghostTrail.isVisible());
		assertFalse(te.crownPeaks.isVisible());
		te.mode.set("Ghosts");
		assertFalse(te.jelloThickness.isVisible());
		assertTrue(te.ghostCount.isVisible());
		assertTrue(te.ghostTrail.isVisible());
		assertFalse(te.crownPeaks.isVisible());
		te.mode.set("Crown");
		assertFalse(te.ghostCount.isVisible());
		assertTrue(te.crownPeaks.isVisible());

		// PearlTrajectory: landing controls hide when showLandingRing is off
		PearlTrajectory pt = mm.get(PearlTrajectory.class);
		assertTrue(pt.landingScale.isVisible());
		assertTrue(pt.landingPulse.isVisible());
		pt.showLandingRing.set(false);
		assertFalse(pt.landingScale.isVisible());
		assertFalse(pt.landingPulse.isVisible());

		// DamagePopups: healColor hides when showHeals is off
		DamagePopups dp = mm.get(DamagePopups.class);
		assertTrue(dp.healColor.isVisible());
		dp.showHeals.set(false);
		assertFalse(dp.healColor.isVisible());

		// Breadcrumbs: nodeSpacing/nodeScale depend on showNodes, colorSpeed hidden in Custom
		Breadcrumbs bc = mm.get(Breadcrumbs.class);
		assertTrue(bc.nodeSpacing.isVisible());
		assertTrue(bc.nodeScale.isVisible());
		assertTrue(bc.colorSpeed.isVisible());
		bc.showNodes.set(false);
		assertFalse(bc.nodeSpacing.isVisible());
		assertFalse(bc.nodeScale.isVisible());
		bc.colorMode.set("Custom");
		assertFalse(bc.colorSpeed.isVisible());

		// BreakHighlight: fill/outline/outerFrame conditional visibility
		BreakHighlight bh = mm.get(BreakHighlight.class);
		assertTrue(bh.fillOpacity.isVisible());
		assertTrue(bh.lineWidth.isVisible());
		assertTrue(bh.outerFrame.isVisible());
		bh.showFill.set(false);
		assertFalse(bh.fillOpacity.isVisible());
		bh.showOutline.set(false);
		assertFalse(bh.outlineOpacity.isVisible());
		assertFalse(bh.lineWidth.isVisible());
		bh.animation.set("Static");
		assertFalse(bh.outerFrame.isVisible());

		// LightOverlay: style-specific cross/tile settings and nightColor
		LightOverlay lo = mm.get(LightOverlay.class);
		assertTrue(lo.crossThickness.isVisible());
		assertFalse(lo.tileSize.isVisible());
		lo.style.set("Tile");
		assertFalse(lo.crossThickness.isVisible());
		assertTrue(lo.tileSize.isVisible());
		lo.style.set("Both");
		assertTrue(lo.crossThickness.isVisible());
		assertTrue(lo.tileSize.isVisible());
		lo.showNightSpawns.set(false);
		assertFalse(lo.nightColor.isVisible());

		// ItemGlow: pillar & ring & rainbow visibility
		ItemGlow ig = mm.get(ItemGlow.class);
		assertTrue(ig.ringRadius.isVisible());
		assertTrue(ig.pillarHeight.isVisible());
		assertTrue(ig.rarityHeightBoost.isVisible());
		assertFalse(ig.rainbowSpeed.isVisible());
		ig.showRing.set(false);
		assertFalse(ig.ringRadius.isVisible());
		ig.showPillar.set(false);
		assertFalse(ig.pillarHeight.isVisible());
		assertFalse(ig.rarityHeightBoost.isVisible());
		ig.colorMode.set("Rainbow");
		assertTrue(ig.rainbowSpeed.isVisible());

		// ChunkBorders: bands & sub-grid visibility
		ChunkBorders cb = mm.get(ChunkBorders.class);
		assertTrue(cb.bandSpacing.isVisible());
		assertTrue(cb.highlightSections.isVisible());
		assertTrue(cb.subStep.isVisible());
		cb.showHorizontalBands.set(false);
		assertFalse(cb.bandSpacing.isVisible());
		assertFalse(cb.highlightSections.isVisible());
		cb.subGrid.set(false);
		assertFalse(cb.subStep.isVisible());

		// BlockOverlay: pulseSpeed, rainbowSpeed, and wireframe width/opacity
		BlockOverlay bo = mm.get(BlockOverlay.class);
		assertFalse(bo.pulseSpeed.isVisible());
		assertFalse(bo.rainbowSpeed.isVisible());
		bo.pulse.set(true);
		assertTrue(bo.pulseSpeed.isVisible());
		bo.outline.set(false);
		assertFalse(bo.width.isVisible());
		bo.glowCorners.set(true);
		assertTrue(bo.width.isVisible());
		assertTrue(bo.outlineOpacity.isVisible());

		// Trails: two-tone gradient & rainbow
		Trails tr = mm.get(Trails.class);
		assertFalse(tr.secondColor.isVisible());
		tr.gradient.set(true);
		assertTrue(tr.secondColor.isVisible());
		tr.rainbow.set(true);
		assertFalse(tr.gradient.isVisible());
		assertFalse(tr.secondColor.isVisible());
		assertTrue(tr.rainbowSpeed.isVisible());

		// Waypoints: markerScale depends on showDiamonds
		Waypoints wp = mm.get(Waypoints.class);
		assertTrue(wp.markerScale.isVisible());
		wp.showDiamonds.set(false);
		assertFalse(wp.markerScale.isVisible());

		// FireAura: ribbonWidth depends on showRibbons
		FireAura fa = mm.get(FireAura.class);
		assertTrue(fa.ribbonWidth.isVisible());
		fa.showRibbons.set(false);
		assertFalse(fa.ribbonWidth.isVisible());
	}

	@Test
	void expandedPureJavaMathHelpersRespectNewSettingParameters() {
		// JumpCircles fadeCurve: Linear > Smooth > Sharp at mid-late progress
		float lin = JumpCircles.fadeAlpha(1.0f, 0.6f, "Linear");
		float smo = JumpCircles.fadeAlpha(1.0f, 0.6f, "Smooth");
		float shp = JumpCircles.fadeAlpha(1.0f, 0.6f, "Sharp");
		assertTrue(lin > smo && smo > shp && shp > 0f);

		// TargetEsp ghostOffset supports arbitrary ghost counts evenly spaced around the circle
		float[] g0 = TargetEsp.ghostOffset(0.0, 1.0, 0, 4, 1.0f, 2.0f);
		float[] g2 = TargetEsp.ghostOffset(0.0, 1.0, 2, 4, 1.0f, 2.0f);
		assertEquals(-g0[0], g2[0], 1e-4f);
		assertEquals(-g0[2], g2[2], 1e-4f);

		// HitParticles stepParticle respects bounce restitution
		HitParticles.Particle lowBounce = new HitParticles.Particle(0, 0.1, 0, 0, -0.3, 0, 0, 0, 0, true, 0f, 20);
		HitParticles.Particle highBounce = new HitParticles.Particle(0, 0.1, 0, 0, -0.3, 0, 0, 0, 0, true, 0f, 20);
		HitParticles.SolidCheck floor = (x, y, z) -> y <= 0.0;
		HitParticles.stepParticle(lowBounce, 1.0, 0.10, floor);
		HitParticles.stepParticle(highBounce, 1.0, 0.90, floor);
		assertTrue(highBounce.vy > lowBounce.vy * 4.0);

		// WorldParticles envelopeAlpha without shimmer stays steady at full baseAlpha mid-life
		float steady = WorldParticles.envelopeAlpha(50f, 100, 1.0f, 0.8f, false);
		assertEquals(0.8f, steady, 1e-5f);

		// EnergyCape waveAmplitude=0 removes ripple difference across colU
		float[] flatL = EnergyCape.computeCapeOffset(1f, -1f, 0.2, 0.0, 1.5f, 1.2f, 0f);
		float[] flatR = EnergyCape.computeCapeOffset(1f, 1f, 0.2, 0.0, 1.5f, 1.2f, 0f);
		assertEquals(flatL[0], flatR[0], 1e-6f);

		// OrbitGems bobAmplitude=0 keeps exact baseHeight
		double[] flatGem = OrbitGems.gemOffset(0, 5, 1.0, 2.0, 1.0, 1.1, 0.0);
		assertEquals(1.1, flatGem[1], 1e-6);
	}

	@Test
	void allExpandedSettingsRoundTripCleanlyThroughConfigManager(@TempDir Path dir) throws Exception {
		ModuleManager writer = registerAll();

		JumpCircles jc = writer.get(JumpCircles.class);
		jc.glowSize.set(2.2);
		jc.fadeCurve.set("Sharp");
		jc.rainbow.set(true);
		jc.rainbowSpeed.set(2.4);
		jc.innerEcho.set(false);
		jc.filledCenter.set(true);

		TargetEsp te = writer.get(TargetEsp.class);
		te.mode.set("Ghosts");
		te.rainbow.set(true);
		te.hurtFlash.set(false);
		te.ghostCount.set(5.0);
		te.ghostTrail.set(20.0);
		te.crownPeaks.set(8.0);
		te.jelloThickness.set(1.8);

		Halo halo = writer.get(Halo.class);
		halo.spinSpeed.set(2.5);
		halo.tilt.set(18.0);
		halo.doubleRing.set(true);
		halo.secondColor.set(0xFF33AAFF);

		Wings wings = writer.get(Wings.class);
		wings.layers.set(2.0);
		wings.flapAmplitude.set(1.6);
		wings.yOffset.set(0.14);
		wings.dynamicFlap.set(false);
		wings.hideSneaking.set(true);

		HitParticles hp = writer.get(HitParticles.class);
		hp.shape.set("Stars");
		hp.spread.set(1.8);
		hp.bounce.set(0.80);
		hp.spinSpeed.set(2.2);
		hp.glowBloom.set(false);

		WorldParticles wp = writer.get(WorldParticles.class);
		wp.heightSpread.set(1.8);
		wp.speed.set(1.6);
		wp.wind.set(2.1);
		wp.spinRate.set(0.5);
		wp.shimmer.set(false);

		Footsteps fs = writer.get(Footsteps.class);
		fs.stride.set(0.95);
		fs.showPad.set(false);
		fs.showLandings.set(false);
		fs.onlySprinting.set(true);
		fs.hideSneaking.set(true);

		PearlTrajectory pt = writer.get(PearlTrajectory.class);
		pt.glow.set(3.2);
		pt.maxSteps.set(220.0);
		pt.landingScale.set(1.5);
		pt.landingPulse.set(false);
		pt.showBows.set(false);
		pt.includePlayerVel.set(false);
		pt.detectFluid.set(false);

		DamagePopups dp = writer.get(DamagePopups.class);
		dp.opacity.set(85.0);
		dp.riseHeight.set(1.4);
		dp.maxRange.set(64.0);
		dp.minDelta.set(1.0);
		dp.showGlow.set(false);
		dp.critHighlight.set(false);
		dp.playersOnly.set(true);
		dp.includeSelf.set(true);

		OrbitRings or = writer.get(OrbitRings.class);
		or.ringCount.set(3.0);
		or.thickness.set(1.7);
		or.heightOffset.set(0.25);
		or.rainbow.set(true);

		Breadcrumbs bc = writer.get(Breadcrumbs.class);
		bc.glowLayer.set(false);
		bc.nodeSpacing.set(2.4);
		bc.nodeScale.set(1.6);
		bc.colorSpeed.set(2.2);

		SwingArc sa = writer.get(SwingArc.class);
		sa.rollAngle.set(32.0);
		sa.alternateCombo.set(false);
		sa.doubleSlash.set(false);
		sa.rainbow.set(true);

		FireAura fa = writer.get(FireAura.class);
		fa.emberSize.set(1.7);
		fa.showRibbons.set(false);
		fa.ribbonWidth.set(1.6);
		fa.rainbow.set(true);

		EnergyCape ec = writer.get(EnergyCape.class);
		ec.flare.set(0.42);
		ec.waveAmplitude.set(1.9);
		ec.shimmer.set(false);
		ec.edgeTrim.set(false);

		BreakHighlight bh = writer.get(BreakHighlight.class);
		bh.showFill.set(false);
		bh.lineWidth.set(0.022);
		bh.fadeDuration.set(320.0);
		bh.pulse.set(true);

		Waypoints way = writer.get(Waypoints.class);
		way.maxDistance.set(1024.0);
		way.pulseSpeed.set(2.0);
		way.showGroundRing.set(false);
		way.markerScale.set(1.8);

		ChunkBorders cb = writer.get(ChunkBorders.class);
		cb.showHorizontalBands.set(false);
		cb.highlightSections.set(false);
		cb.subStep.set(8.0);
		cb.rainbow.set(true);

		LightOverlay lo = writer.get(LightOverlay.class);
		lo.scanInterval.set(10.0);
		lo.yOffset.set(0.05);
		lo.distanceFade.set(false);
		lo.pulseAlways.set(true);
		lo.crossThickness.set(0.07);
		lo.tileSize.set(0.46);

		ItemGlow ig = writer.get(ItemGlow.class);
		ig.showRing.set(false);
		ig.showPillar.set(false);
		ig.rarityHeightBoost.set(false);
		ig.pulseSpeed.set(2.2);
		ig.colorMode.set("Rainbow");
		ig.rainbowSpeed.set(2.0);
		ig.rareOnly.set(true);
		ig.distanceFade.set(false);

		OrbitGems og = writer.get(OrbitGems.class);
		og.heightOffset.set(0.3);
		og.bobHeight.set(0.32);
		og.showAura.set(false);
		og.rainbow.set(true);

		ChinaHat ch = writer.get(ChinaHat.class);
		ch.yOffset.set(0.18);
		ch.spinSpeed.set(2.5);
		ch.segments.set(24.0);
		ch.brimOutline.set(false);
		ch.hideSneaking.set(true);

		Trails tr = writer.get(Trails.class);
		tr.yOffset.set(0.45);
		tr.topOpacity.set(60.0);
		tr.edgeGlow.set(true);
		tr.onlySprinting.set(true);
		tr.gradient.set(true);
		tr.secondColor.set(0xFF12ABEF);

		BlockOverlay bo = writer.get(BlockOverlay.class);
		bo.glowCorners.set(true);
		bo.outlineOpacity.set(70.0);
		bo.expand.set(0.012);
		bo.pulse.set(true);
		bo.pulseSpeed.set(2.8);

		Path file = dir.resolve("batch_a_config.json");
		ConfigManager saveCfg = new ConfigManager(writer, file);
		JsonObject json = saveCfg.toJson();
		saveCfg.save();

		ModuleManager reader = registerAll();
		ConfigManager loadCfg = new ConfigManager(reader, file);
		assertTrue(loadCfg.load());
		assertEquals(0, loadCfg.fromJson(json));

		assertEquals(2.2, reader.get(JumpCircles.class).glowSize.get(), 1e-6);
		assertEquals("Sharp", reader.get(JumpCircles.class).fadeCurve.get());
		assertTrue(reader.get(JumpCircles.class).filledCenter.isEnabled());
		assertEquals(5, reader.get(TargetEsp.class).ghostCount.intValue());
		assertEquals(18, reader.get(Halo.class).tilt.intValue());
		assertTrue(reader.get(Halo.class).doubleRing.isEnabled());
		assertEquals(2, reader.get(Wings.class).layers.intValue());
		assertEquals("Stars", reader.get(HitParticles.class).shape.get());
		assertEquals(0.80, reader.get(HitParticles.class).bounce.get(), 1e-6);
		assertEquals(2.1, reader.get(WorldParticles.class).wind.get(), 1e-6);
		assertTrue(reader.get(Footsteps.class).onlySprinting.isEnabled());
		assertEquals(220, reader.get(PearlTrajectory.class).maxSteps.intValue());
		assertTrue(reader.get(DamagePopups.class).playersOnly.isEnabled());
		assertEquals(3, reader.get(OrbitRings.class).ringCount.intValue());
		assertEquals(2.4, reader.get(Breadcrumbs.class).nodeSpacing.get(), 1e-6);
		assertEquals(32, reader.get(SwingArc.class).rollAngle.intValue());
		assertEquals(1.7, reader.get(FireAura.class).emberSize.get(), 1e-6);
		assertEquals(0.42, reader.get(EnergyCape.class).flare.get(), 1e-6);
		assertEquals(320, reader.get(BreakHighlight.class).fadeDuration.intValue());
		assertEquals(1024, reader.get(Waypoints.class).maxDistance.intValue());
		assertEquals(8, reader.get(ChunkBorders.class).subStep.intValue());
		assertEquals(10, reader.get(LightOverlay.class).scanInterval.intValue());
		assertEquals("Rainbow", reader.get(ItemGlow.class).colorMode.get());
		assertTrue(reader.get(ItemGlow.class).rareOnly.isEnabled());
		assertEquals(0.32, reader.get(OrbitGems.class).bobHeight.get(), 1e-6);
		assertEquals(24, reader.get(ChinaHat.class).segments.intValue());
		assertTrue(reader.get(Trails.class).edgeGlow.isEnabled());
		assertTrue(reader.get(BlockOverlay.class).glowCorners.isEnabled());
		assertEquals(2.8, reader.get(BlockOverlay.class).pulseSpeed.get(), 1e-6);
	}
}
