package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Render Tweaks › Bad Effects: no blindness/darkness fog. */
@Mixin(MobEffectFogEnvironment.class)
public abstract class MobEffectFogEnvironmentMixin {
	@Inject(method = "isApplicable", at = @At("HEAD"), cancellable = true)
	private void visualclient$noEffectFog(FogType fogType, Entity entity, CallbackInfoReturnable<Boolean> cir) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt != null && rt.badEffects.isEnabled()) {
			cir.setReturnValue(false);
		}
	}
}
