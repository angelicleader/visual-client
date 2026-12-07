package dev.angelicleader.visual.modules;

import dev.angelicleader.visual.module.ModuleManager;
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
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.InteractionResult;

/** Registers and hooks the 10 Visual Tweaks & QoL Utility modules. */
public final class VisualsUtilBatch {
	private VisualsUtilBatch() {
	}

	/** Registers all 10 Visuals & Utilities modules (all disabled by default). */
	public static void registerAll(ModuleManager modules) {
		modules.register(new CameraTweaks());
		modules.register(new CustomFov());
		modules.register(new ScreenEffects());
		modules.register(new HitMarker());
		modules.register(new KillEffects());
		modules.register(new DeathMarker());
		modules.register(new LowShield());
		modules.register(new ArmorAlert());
		modules.register(new ToggleSprint());
		modules.register(new WindowTitle());
	}

	/** Wires client-side Fabric callbacks used by this batch (AttackEntityCallback for HitMarker). */
	public static void initEvents(ModuleManager modules) {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				HitMarker hm = modules.get(HitMarker.class);
				if (hm != null && hm.isEnabled()) {
					hm.onAttack(entity);
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** Submits 3D world-space visual geometry for Kill Effects and Death Marker. */
	public static void submitWorld(SubmitNodeCollector collector, CameraRenderState camera) {
		KillEffects killEffects = ModuleHooks.active(KillEffects.class);
		if (killEffects != null) {
			killEffects.submit(collector, camera);
		}
		DeathMarker deathMarker = ModuleHooks.active(DeathMarker.class);
		if (deathMarker != null) {
			deathMarker.submit(collector, camera);
		}
	}

	/** Draws 2D screen overlays for Screen FX and Hitmarker. */
	public static void renderOverlay(GuiGraphicsExtractor g, DeltaTracker delta) {
		ScreenEffects screenEffects = ModuleHooks.active(ScreenEffects.class);
		if (screenEffects != null) {
			screenEffects.render(g, delta);
		}
		HitMarker hitMarker = ModuleHooks.active(HitMarker.class);
		if (hitMarker != null) {
			hitMarker.render(g, delta);
		}
	}
}
