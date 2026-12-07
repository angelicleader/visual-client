package dev.angelicleader.visual.mixin.extra;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CustomFov;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dynamic FOV: scales and filters sprint, speed potion, flying, and bow FOV modifiers. */
@Mixin(AbstractClientPlayer.class)
public abstract class CustomFovMixin {
	@Inject(method = "getFieldOfViewModifier(ZF)F", at = @At("HEAD"), cancellable = true)
	private void visualclient$customFov(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> cir) {
		CustomFov mod = ModuleHooks.active(CustomFov.class);
		if (mod == null) {
			return;
		}
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		cir.setReturnValue(mod.computeForPlayer(self, firstPerson, fovEffectScale));
	}
}
