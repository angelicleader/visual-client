package dev.angelicleader.visual.mixin.world;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.EntityScale;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Entity Scale: multiplies extracted LivingEntityRenderState.scale for cosmetic client-side scaling. */
@Mixin(LivingEntityRenderer.class)
public abstract class EntityScaleMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("RETURN"))
	private void visualclient$entityScale(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
		EntityScale es = ModuleHooks.active(EntityScale.class);
		if (es != null && es.shouldScale(entity)) {
			state.scale *= es.scaleFactorFor(entity);
		}
	}
}
