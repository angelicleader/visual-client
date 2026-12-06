package dev.angelicleader.visual.mixin.utilities;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.HideToasts;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Toasts. */
@Mixin(ToastManager.class)
public abstract class ToastManagerMixin {
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void visualclient$hide(Toast toast, CallbackInfo ci) {
		HideToasts ht = ModuleHooks.active(HideToasts.class);
		if (ht != null && ht.hides(toast)) {
			ci.cancel();
		}
	}
}
