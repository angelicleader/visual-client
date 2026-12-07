package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.ModuleManager;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.InteractionResult;

/**
 * Registers, wires events for, and submits world rendering for the 10 3D World Visual modules.
 * All modules use {@link SubmitNodeCollector} + {@code RenderTypes.debugQuads()} so they render
 * identically on both Vulkan and OpenGL backends.
 */
public final class Visuals3dBatch {
	private Visuals3dBatch() {
	}

	/** Registers all 10 3D visual modules (all disabled by default). */
	public static void registerAll(ModuleManager modules) {
		modules.register(new JumpCircles());
		modules.register(new TargetEsp());
		modules.register(new Halo());
		modules.register(new Wings());
		modules.register(new HitParticles());
		modules.register(new WorldParticles());
		modules.register(new Footsteps());
		modules.register(new PearlTrajectory());
		modules.register(new DamagePopups());
		modules.register(new OrbitRings());
	}

	/** Wires client events needed by this batch (attack bursts for {@link HitParticles}). */
	public static void initEvents(ModuleManager modules) {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				HitParticles hitParticles = modules.get(HitParticles.class);
				if (hitParticles != null && hitParticles.isEnabled()) {
					hitParticles.onAttack(entity);
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** Submits 3D world geometry for every enabled module in this batch. */
	public static void submitWorld(SubmitNodeCollector collector, CameraRenderState camera) {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return;
		}
		submitWorld(vc.modules(), collector, camera);
	}

	/** Submits 3D world geometry for every enabled batch module registered in {@code modules}. */
	public static void submitWorld(ModuleManager modules, SubmitNodeCollector collector, CameraRenderState camera) {
		if (modules == null || collector == null || camera == null) {
			return;
		}
		JumpCircles jumpCircles = modules.get(JumpCircles.class);
		if (jumpCircles != null && jumpCircles.isEnabled()) {
			jumpCircles.submit(collector, camera);
		}
		TargetEsp targetEsp = modules.get(TargetEsp.class);
		if (targetEsp != null && targetEsp.isEnabled()) {
			targetEsp.submit(collector, camera);
		}
		Halo halo = modules.get(Halo.class);
		if (halo != null && halo.isEnabled()) {
			halo.submit(collector, camera);
		}
		Wings wings = modules.get(Wings.class);
		if (wings != null && wings.isEnabled()) {
			wings.submit(collector, camera);
		}
		HitParticles hitParticles = modules.get(HitParticles.class);
		if (hitParticles != null && hitParticles.isEnabled()) {
			hitParticles.submit(collector, camera);
		}
		WorldParticles worldParticles = modules.get(WorldParticles.class);
		if (worldParticles != null && worldParticles.isEnabled()) {
			worldParticles.submit(collector, camera);
		}
		Footsteps footsteps = modules.get(Footsteps.class);
		if (footsteps != null && footsteps.isEnabled()) {
			footsteps.submit(collector, camera);
		}
		PearlTrajectory trajectory = modules.get(PearlTrajectory.class);
		if (trajectory != null && trajectory.isEnabled()) {
			trajectory.submit(collector, camera);
		}
		DamagePopups damagePopups = modules.get(DamagePopups.class);
		if (damagePopups != null && damagePopups.isEnabled()) {
			damagePopups.submit(collector, camera);
		}
		OrbitRings orbitRings = modules.get(OrbitRings.class);
		if (orbitRings != null && orbitRings.isEnabled()) {
			orbitRings.submit(collector, camera);
		}
	}
}
