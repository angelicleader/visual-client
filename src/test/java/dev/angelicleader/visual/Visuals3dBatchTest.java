package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualModules;
import dev.angelicleader.visual.modules.visuals.DamagePopups;
import dev.angelicleader.visual.modules.visuals.Footsteps;
import dev.angelicleader.visual.modules.visuals.Halo;
import dev.angelicleader.visual.modules.visuals.HitParticles;
import dev.angelicleader.visual.modules.visuals.JumpCircles;
import dev.angelicleader.visual.modules.visuals.OrbitRings;
import dev.angelicleader.visual.modules.visuals.PearlTrajectory;
import dev.angelicleader.visual.modules.visuals.TargetEsp;
import dev.angelicleader.visual.modules.visuals.Visual3dGeo;
import dev.angelicleader.visual.modules.visuals.Visuals3dBatch;
import dev.angelicleader.visual.modules.visuals.Wings;
import dev.angelicleader.visual.modules.visuals.WorldParticles;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Visuals3dBatchTest {

	@Test
	void registersAllTenModulesDisabledByDefaultAndCompatibleWithExistingModules() {
		ModuleManager batchOnly = new ModuleManager();
		Visuals3dBatch.registerAll(batchOnly);
		assertEquals(10, batchOnly.getModules().size());

		ModuleManager mm = new ModuleManager();
		VisualModules.registerAll(mm);
		assertTrue(mm.getModules().size() >= 28);

		List<String> expectedNames = List.of(
				"Jump Circles",
				"Target ESP",
				"Halo",
				"Wings",
				"Hit Particles",
				"World Particles",
				"Footsteps",
				"Trajectory",
				"Damage Popups",
				"Orbit Rings"
		);
		for (String name : expectedNames) {
			Module m = mm.get(name);
			assertNotNull(m, "Missing module: " + name);
			assertEquals(Category.VISUALS, m.getCategory(), name + " must be in VISUALS");
			assertFalse(m.isEnabled(), name + " must default to disabled");
			assertFalse(m.getDescription().isBlank(), name + " must have a description");
			assertFalse(m.getSettings().isEmpty(), name + " must have settings");
		}
	}

	@Test
	void settingsRoundTripThroughConfigManager(@TempDir Path dir) {
		ModuleManager writer = new ModuleManager();
		Visuals3dBatch.registerAll(writer);

		JumpCircles jc = writer.get(JumpCircles.class);
		jc.setEnabled(true);
		jc.radius.set(2.1);
		jc.duration.set(1.8);
		jc.ringWidth.set(0.30);
		jc.opacity.set(65.0);
		jc.useAccent.set(false);
		jc.first.set(0xFF112233);
		jc.second.set(0xFF445566);
		jc.spinSpeed.set(2.5);

		TargetEsp te = writer.get(TargetEsp.class);
		te.setEnabled(true);
		te.mode.set("Ghosts");
		te.radius.set(1.15);
		te.speed.set(2.4);

		Halo halo = writer.get(Halo.class);
		halo.firstPerson.set(true);
		halo.bobbing.set(0.12);

		Wings wings = writer.get(Wings.class);
		wings.span.set(1.75);
		wings.flapSpeed.set(2.2);

		HitParticles hp = writer.get(HitParticles.class);
		hp.count.set(25.0);
		hp.gravity.set(1.5);

		WorldParticles wp = writer.get(WorldParticles.class);
		wp.mode.set("Sakura");
		wp.density.set(90.0);
		wp.range.set(18.0);

		Footsteps fs = writer.get(Footsteps.class);
		fs.size.set(0.60);
		fs.duration.set(2.5);

		PearlTrajectory pt = writer.get(PearlTrajectory.class);
		pt.width.set(0.09);
		pt.showLandingRing.set(false);

		DamagePopups dp = writer.get(DamagePopups.class);
		dp.scale.set(1.6);
		dp.showHeals.set(false);
		dp.damageColor.set(0xFFFF1122);
		dp.healColor.set(0xFF22FF66);

		OrbitRings or = writer.get(OrbitRings.class);
		or.tilt.set(45.0);
		or.orbNodes.set(false);
		or.firstPerson.set(true);

		ConfigManager writeCfg = new ConfigManager(writer, dir.resolve("config.json"));
		JsonObject json = writeCfg.toJson();

		ModuleManager reader = new ModuleManager();
		Visuals3dBatch.registerAll(reader);
		ConfigManager readCfg = new ConfigManager(reader, dir.resolve("config.json"));
		assertEquals(0, readCfg.fromJson(json));

		assertTrue(reader.get(JumpCircles.class).isEnabled());
		assertEquals(2.1, reader.get(JumpCircles.class).radius.get(), 1e-6);
		assertEquals(0xFF112233, reader.get(JumpCircles.class).first.argb());
		assertEquals(2.5, reader.get(JumpCircles.class).spinSpeed.get(), 1e-6);
		assertEquals("Ghosts", reader.get(TargetEsp.class).mode.get());
		assertTrue(reader.get(Halo.class).firstPerson.isEnabled());
		assertEquals(1.75, reader.get(Wings.class).span.get(), 1e-6);
		assertEquals(25, reader.get(HitParticles.class).count.intValue());
		assertEquals("Sakura", reader.get(WorldParticles.class).mode.get());
		assertEquals(0.60, reader.get(Footsteps.class).size.get(), 1e-6);
		assertFalse(reader.get(PearlTrajectory.class).showLandingRing.isEnabled());
		assertFalse(reader.get(DamagePopups.class).showHeals.isEnabled());
		assertEquals(0xFFFF1122, reader.get(DamagePopups.class).damageColor.argb());
		assertEquals(45.0, reader.get(OrbitRings.class).tilt.get(), 1e-6);
		assertFalse(reader.get(OrbitRings.class).orbNodes.isEnabled());
	}

	@Test
	void jumpCircleTriggerExpansionAndFadeCurve() {
		assertTrue(JumpCircles.shouldSpawnJump(true, false, 0.42));
		assertFalse(JumpCircles.shouldSpawnJump(true, true, 0.42));
		assertFalse(JumpCircles.shouldSpawnJump(false, false, 0.42));
		assertFalse(JumpCircles.shouldSpawnJump(true, false, -0.05));
		assertFalse(JumpCircles.shouldSpawnJump(true, false, 0.0));

		float r0 = JumpCircles.expandedRadius(2.0f, 0f);
		float rMid = JumpCircles.expandedRadius(2.0f, 0.5f);
		float rEnd = JumpCircles.expandedRadius(2.0f, 1.0f);
		assertTrue(r0 > 0f && r0 < rMid);
		assertTrue(rMid > 1.5f && rMid < rEnd); // OUT_CUBIC rises quickly early
		assertEquals(2.0f, rEnd, 1e-5f);

		assertEquals(0f, JumpCircles.fadeAlpha(0.8f, 0f), 1e-5f);
		assertEquals(0f, JumpCircles.fadeAlpha(0.8f, 1f), 1e-5f);
		float aPeak = JumpCircles.fadeAlpha(0.8f, 0.08f);
		float aMid = JumpCircles.fadeAlpha(0.8f, 0.5f);
		float aLate = JumpCircles.fadeAlpha(0.8f, 0.85f);
		assertEquals(0.8f, aPeak, 1e-4f);
		assertTrue(aPeak > aMid && aMid > aLate && aLate > 0f);
	}

	@Test
	void trajectorySimulationMatchesBallisticsAndTangentBases() {
		// Bow draw curve matches vanilla
		assertEquals(0f, PearlTrajectory.bowPowerForTicks(0), 1e-6f);
		assertTrue(PearlTrajectory.bowPowerForTicks(10) > 0.4f && PearlTrajectory.bowPowerForTicks(10) < 0.6f);
		assertEquals(1f, PearlTrajectory.bowPowerForTicks(20), 1e-6f);
		assertEquals(1f, PearlTrajectory.bowPowerForTicks(40), 1e-6f);

		// Facing South (yRot=0, xRot=0): pearl launches primarily along +Z
		PearlTrajectory.SimState start = PearlTrajectory.initialState(0, 65, 0, 0f, 0f,
				PearlTrajectory.ProjectileSpec.THROWABLE, 0, -0.5, 0, true);
		assertEquals(0.0, start.vx(), 1e-5);
		assertEquals(0.0, start.vy(), 1e-5); // player vertical velocity ignored when grounded
		assertEquals(1.5, start.vz(), 1e-5);

		// One tick in air moves forward, applies 0.99 drag and -0.03 gravity
		PearlTrajectory.SimState nextAir = PearlTrajectory.advance(start, PearlTrajectory.ProjectileSpec.THROWABLE, false);
		assertEquals(start.z() + 1.5, nextAir.z(), 1e-6);
		assertEquals(1.5 * 0.99, nextAir.vz(), 1e-6);
		assertEquals(-0.03, nextAir.vy(), 1e-6);

		// Water applies stronger drag (0.80) than air (0.99)
		PearlTrajectory.SimState nextWater = PearlTrajectory.advance(start, PearlTrajectory.ProjectileSpec.THROWABLE, true);
		assertTrue(nextWater.vz() < nextAir.vz());
		assertEquals(1.5 * 0.80, nextWater.vz(), 1e-6);

		// Splash potion throws slightly upwards due to -20 deg pitch offset
		PearlTrajectory.SimState potion = PearlTrajectory.initialState(0, 65, 0, 0f, 0f,
				PearlTrajectory.ProjectileSpec.POTION, 0, 0, 0, true);
		assertTrue(potion.vy() > 0.1);

		// Every block face produces an orthonormal tangent basis perpendicular to the face normal
		for (Direction dir : Direction.values()) {
			float[] b = PearlTrajectory.faceTangentBasis(dir);
			float lenU = (float) Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
			float lenV = (float) Math.sqrt(b[3] * b[3] + b[4] * b[4] + b[5] * b[5]);
			float dotUV = b[0] * b[3] + b[1] * b[4] + b[2] * b[5];
			float dotUN = b[0] * dir.getStepX() + b[1] * dir.getStepY() + b[2] * dir.getStepZ();
			float dotVN = b[3] * dir.getStepX() + b[4] * dir.getStepY() + b[5] * dir.getStepZ();
			assertEquals(1f, lenU, 1e-5f);
			assertEquals(1f, lenV, 1e-5f);
			assertEquals(0f, dotUV, 1e-5f);
			assertEquals(0f, dotUN, 1e-5f);
			assertEquals(0f, dotVN, 1e-5f);
		}
	}

	@Test
	void hitParticlePhysicsAppliesGravityDragBounceAndSpin() {
		HitParticles.Particle p = new HitParticles.Particle(0, 0.2, 0, 0.2, -0.3, 0.1, 0.1f, 0.2f, -0.1f, true, 0.5f, 20);
		// Solid floor at y <= 0
		HitParticles.SolidCheck floor = (x, y, z) -> y <= 0.0;

		HitParticles.stepParticle(p, 1.0, floor);
		assertEquals(1, p.ageTicks);
		assertEquals(0.1f, p.rotX, 1e-5f);
		assertEquals(0.2f, p.rotY, 1e-5f);
		// Should have bounced off the floor: y stays > 0, vy is now positive (upward), horizontal speed damped
		assertTrue(p.y > 0.0);
		assertTrue(p.vy > 0.0);
		assertTrue(p.vx < 0.2 * 0.965);

		// Free fall in open air moves downward under gravity
		HitParticles.Particle free = new HitParticles.Particle(0, 10, 0, 0, 0, 0, 0, 0, 0, false, 0f, 20);
		HitParticles.stepParticle(free, 1.0, (x, y, z) -> false);
		assertTrue(free.vy < 0);
		assertTrue(free.y < 10.0);
		assertEquals(10.0, free.prevY, 1e-6);

		assertEquals(1f, HitParticles.fadeAlpha(0f, 20), 1e-5f);
		assertEquals(0.25f, HitParticles.fadeAlpha(10f, 20), 1e-5f);
		assertEquals(0f, HitParticles.fadeAlpha(20f, 20), 1e-5f);

		HitParticles mod = new HitParticles();
		mod.spawnBurst(0, 5, 0, 12, 20);
		assertEquals(12, mod.particleCount());
	}

	@Test
	void damagePopupFormattingAnd3dDigitGlyphGeometryMath() {
		assertEquals("-7", DamagePopups.formatHealthDelta(-7.0f));
		assertEquals("+4", DamagePopups.formatHealthDelta(4.0f));
		assertEquals("-2.5", DamagePopups.formatHealthDelta(-2.5f));
		assertEquals("+1.5", DamagePopups.formatHealthDelta(1.5f));

		for (char d = '0'; d <= '9'; d++) {
			int[] rows = Visual3dGeo.glyphRows(d);
			assertNotNull(rows, "Glyph missing for digit " + d);
			assertEquals(5, rows.length);
			assertEquals(3, Visual3dGeo.glyphColumns(d));
			assertTrue(Visual3dGeo.countTextQuads(String.valueOf(d)) >= 6);
		}
		assertNotNull(Visual3dGeo.glyphRows('-'));
		assertNotNull(Visual3dGeo.glyphRows('+'));
		assertNotNull(Visual3dGeo.glyphRows('.'));
		assertNull(Visual3dGeo.glyphRows('?'));

		// "-7" => 3 cols ('-') + 1 gap + 3 cols ('7') = 7 cols; quads = 3 ('-') + 7 ('7') = 10
		assertEquals(7, Visual3dGeo.measureTextColumns("-7"));
		assertEquals(10, Visual3dGeo.countTextQuads("-7"));
		// "+4.5" => 3+1 + 3+1 + 1+1 + 3 = 13 cols
		assertEquals(13, Visual3dGeo.measureTextColumns("+4.5"));
		assertEquals(0, Visual3dGeo.measureTextColumns(""));
		assertEquals(0, Visual3dGeo.countTextQuads("???"));

		assertEquals(0f, DamagePopups.popupAlpha(0f), 1e-5f);
		assertEquals(1f, DamagePopups.popupAlpha(0.35f), 1e-5f);
		assertEquals(0f, DamagePopups.popupAlpha(1f), 1e-5f);
		assertTrue(DamagePopups.popupRise(0.5f) > 0.5f);
		assertTrue(DamagePopups.popupScale(1.0f, 0.5f) > 0.9f);
	}

	@Test
	void auraAndAmbientGeometryHelpersMaintainInvariants() {
		// OrbitRings tilted basis must be strictly orthonormal for any tilt & yaw
		float[] b = OrbitRings.tiltedBasis((float) Math.toRadians(35.0), 1.23f);
		float lenU = (float) Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
		float lenV = (float) Math.sqrt(b[3] * b[3] + b[4] * b[4] + b[5] * b[5]);
		float dot = b[0] * b[3] + b[1] * b[4] + b[2] * b[5];
		assertEquals(1f, lenU, 1e-5f);
		assertEquals(1f, lenV, 1e-5f);
		assertEquals(0f, dot, 1e-5f);

		// TargetEsp Jello height stays within entity bounds and 3 ghosts sit on orbit radius r
		for (int i = 0; i < 20; i++) {
			float frac = TargetEsp.jelloHeightFraction(i * 0.25, 1.5);
			assertTrue(frac >= 0.079f && frac <= 0.921f);
		}
		float[] g0 = TargetEsp.ghostOffset(1.0, 1.2, 0, 0.8f, 1.8f);
		float[] g1 = TargetEsp.ghostOffset(1.0, 1.2, 1, 0.8f, 1.8f);
		assertEquals(0.8f, (float) Math.hypot(g0[0], g0[2]), 1e-4f);
		assertEquals(0.8f, (float) Math.hypot(g1[0], g1[2]), 1e-4f);
		// Distance in XZ between two ghosts 120 deg apart on radius 0.8 is 0.8 * sqrt(3)
		float sep = (float) Math.hypot(g0[0] - g1[0], g0[2] - g1[2]);
		assertEquals(0.8f * (float) Math.sqrt(3.0), sep, 1e-4f);

		// Wings flap faster when flying > airborne > sprinting > walking > idle
		float idle = Wings.activityMultiplier(true, false, false, 0.0);
		float walk = Wings.activityMultiplier(true, false, false, 0.08);
		float sprint = Wings.activityMultiplier(true, false, true, 0.20);
		float jump = Wings.activityMultiplier(false, false, false, 0.10);
		float fly = Wings.activityMultiplier(false, true, false, 0.10);
		assertTrue(fly > jump && jump > sprint && sprint > walk && walk > idle);

		// WorldParticles & Footsteps smooth fade envelopes
		assertEquals(0f, WorldParticles.envelopeAlpha(0f, 100, 0f, 0.8f), 1e-5f);
		assertEquals(0f, WorldParticles.envelopeAlpha(100f, 100, 0f, 0.8f), 1e-5f);
		assertTrue(WorldParticles.envelopeAlpha(50f, 100, 0f, 0.8f) > 0.3f);
		assertEquals(0f, Footsteps.stepAlpha(0.75f, 0f), 1e-5f);
		assertEquals(0f, Footsteps.stepAlpha(0.75f, 1f), 1e-5f);
		assertTrue(Footsteps.stepAlpha(0.75f, 0.2f) > 0.4f);
	}
}
