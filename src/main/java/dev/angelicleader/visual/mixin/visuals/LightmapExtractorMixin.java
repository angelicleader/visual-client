package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.FullBright;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Full Bright and the darkness pulse of Render Tweaks › Bad Effects. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapExtractorMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void visualclient$fullBright(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
		if (!state.needsUpdate) {
			return;
		}
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt != null && rt.badEffects.isEnabled()) {
			state.darknessEffectScale = 0f;
		}
		FullBright fb = ModuleHooks.active(FullBright.class);
		if (fb != null) {
			fb.apply(state);
		}
	}
}
