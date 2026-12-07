package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zoom: scroll while holding the zoom key changes the zoom; mouse sensitivity follows the zoom. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void visualclient$zoomScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		Zoom zoom = ModuleHooks.active(Zoom.class);
		if (zoom != null && mc.gui.screen() == null && mc.player != null && handle == mc.getWindow().handle() && zoom.onScroll(yoffset)) {
			ci.cancel();
		}
	}

	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void visualclient$zoomSensitivity(LocalPlayer player, double x, double y, Operation<Void> original) {
		Zoom zoom = ModuleHooks.active(Zoom.class);
		if (zoom != null) {
			double s = zoom.sensitivityScale();
			double[] smoothed = zoom.filterMouse(x * s, y * s);
			original.call(player, smoothed[0], smoothed[1]);
			return;
		}
		original.call(player, x, y);
	}
}
