package dev.angelicleader.visual.mixin.utilities;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hide Toasts: hides selected toast categories, suppresses Now Playing toast, and scales display duration. */
@Mixin(ToastManager.class)
public abstract class ToastManagerMixin {
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void visualclient$hide(Toast toast, CallbackInfo ci) {
		HideToasts ht = ModuleHooks.active(HideToasts.class);
		if (ht != null && ht.hides(toast)) {
			ci.cancel();
		}
	}

	@Inject(method = "showNowPlayingToast", at = @At("HEAD"), cancellable = true)
	private void visualclient$hideNowPlaying(CallbackInfo ci) {
		HideToasts ht = ModuleHooks.active(HideToasts.class);
		if (ht != null && ht.hidesNowPlaying()) {
			ci.cancel();
		}
	}

	@Inject(method = "getNotificationDisplayTimeMultiplier", at = @At("RETURN"), cancellable = true)
	private void visualclient$durationScale(CallbackInfoReturnable<Double> cir) {
		HideToasts ht = ModuleHooks.active(HideToasts.class);
		if (ht != null) {
			cir.setReturnValue(cir.getReturnValueD() * ht.durationMultiplier());
		}
	}
}
