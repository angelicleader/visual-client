package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CustomFog;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Fog (open air) and No Fluid (water/lava fog distance). */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void visualclient$fog(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darken, ClientLevel level,
			CallbackInfoReturnable<FogData> cir) {
		FogData fog = cir.getReturnValue();
		FogType type = camera.getFluidInCamera();
		if (type == FogType.NONE) {
			CustomFog cf = ModuleHooks.active(CustomFog.class);
			String dimId = level != null ? level.dimension().identifier().toString() : null;
			if (cf != null && cf.affectsDimension(dimId)) {
				cf.apply(fog);
			}
		} else {
			NoFluid nf = ModuleHooks.active(NoFluid.class);
			if (nf != null && nf.affects(type)) {
				nf.apply(fog, type);
			}
		}
	}
}
