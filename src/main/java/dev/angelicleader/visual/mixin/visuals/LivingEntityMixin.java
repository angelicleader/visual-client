package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hand Animations › Animation Speed: length of your own client-side swing animation (packets are unaffected). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true)
	private void visualclient$swingSpeed(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == Minecraft.getInstance().player) {
			HandAnimations ha = ModuleHooks.active(HandAnimations.class);
			if (ha != null) {
				cir.setReturnValue(ha.swingDuration(cir.getReturnValueI()));
			}
		}
	}
}
