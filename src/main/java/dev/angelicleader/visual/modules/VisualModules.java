package dev.angelicleader.visual.modules;

import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import dev.angelicleader.visual.modules.utilities.Optimization;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.HitColor;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import dev.angelicleader.visual.modules.visuals.Trails;
import dev.angelicleader.visual.modules.visuals.Visuals3dBatch;
import dev.angelicleader.visual.modules.visuals.VisualsFxBatch;
import dev.angelicleader.visual.modules.visuals.Zoom;

/** Registers the Visuals and Utilities modules (kept here so VisualClient only needs one line). */
public final class VisualModules {
	private VisualModules() {
	}

	public static void registerAll(ModuleManager modules) {
		modules.register(new FullBright());
		modules.register(new Zoom());
		modules.register(new Atmosphere());
		modules.register(new CustomFog());
		modules.register(new NoFluid());
		modules.register(new AspectRatio());
		modules.register(new BlockOverlay());
		modules.register(new RenderTweaks());
		modules.register(new CustomHand());
		modules.register(new HandAnimations());
		modules.register(new SelfNametag());
		modules.register(new HitColor());
		modules.register(new ChinaHat());
		modules.register(new Trails());
		modules.register(new ChatHelper());
		modules.register(new Optimization());
		modules.register(new HideToasts());
		modules.register(new dev.angelicleader.visual.modules.utilities.FreeLook());
		Visuals3dBatch.registerAll(modules);
		VisualsFxBatch.registerAll(modules);
		VisualsUtilBatch.registerAll(modules);
		VisualsWorldBatch.registerAll(modules);
	}
}
