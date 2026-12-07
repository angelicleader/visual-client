package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.ModuleHooks;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.InteractionResult;

/**
 * Registers, wires events for, and dispatches world-space rendering for the Visuals FX batch (10 modules).
 */
public final class VisualsFxBatch {
	private VisualsFxBatch() {
	}

	/** Registers all 10 Visuals FX modules (default enabled = false). */
	public static void registerAll(ModuleManager modules) {
		modules.register(new Breadcrumbs());
		modules.register(new SwingArc());
		modules.register(new FireAura());
		modules.register(new EnergyCape());
		modules.register(new BreakHighlight());
		modules.register(new Waypoints());
		modules.register(new ChunkBorders());
		modules.register(new LightOverlay());
		modules.register(new ItemGlow());
		modules.register(new OrbitGems());
	}

	/** Registers Fabric client events needed by the Visuals FX batch. */
	public static void initEvents(ModuleManager modules) {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player instanceof LocalPlayer lp) {
				SwingArc arc = modules.get(SwingArc.class);
				if (arc != null && arc.isEnabled()) {
					arc.onAttack(lp);
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** Dispatches 3D world rendering to every enabled module in the Visuals FX batch. */
	public static void submitWorld(SubmitNodeCollector collector, CameraRenderState camera) {
		Breadcrumbs breadcrumbs = ModuleHooks.active(Breadcrumbs.class);
		if (breadcrumbs != null) {
			breadcrumbs.submit(collector, camera);
		}
		SwingArc swingArc = ModuleHooks.active(SwingArc.class);
		if (swingArc != null) {
			swingArc.submit(collector, camera);
		}
		FireAura fireAura = ModuleHooks.active(FireAura.class);
		if (fireAura != null) {
			fireAura.submit(collector, camera);
		}
		EnergyCape cape = ModuleHooks.active(EnergyCape.class);
		if (cape != null) {
			cape.submit(collector, camera);
		}
		BreakHighlight breakHighlight = ModuleHooks.active(BreakHighlight.class);
		if (breakHighlight != null) {
			breakHighlight.submit(collector, camera);
		}
		Waypoints waypoints = ModuleHooks.active(Waypoints.class);
		if (waypoints != null) {
			waypoints.submit(collector, camera);
		}
		ChunkBorders chunkBorders = ModuleHooks.active(ChunkBorders.class);
		if (chunkBorders != null) {
			chunkBorders.submit(collector, camera);
		}
		LightOverlay lightOverlay = ModuleHooks.active(LightOverlay.class);
		if (lightOverlay != null) {
			lightOverlay.submit(collector, camera);
		}
		ItemGlow itemGlow = ModuleHooks.active(ItemGlow.class);
		if (itemGlow != null) {
			itemGlow.submit(collector, camera);
		}
		OrbitGems orbitGems = ModuleHooks.active(OrbitGems.class);
		if (orbitGems != null) {
			orbitGems.submit(collector, camera);
		}
	}
}
