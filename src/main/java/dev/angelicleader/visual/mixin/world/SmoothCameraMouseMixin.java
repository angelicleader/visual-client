package dev.angelicleader.visual.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.SmoothCamera;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Smooth Camera: framerate-independent exponential damping on mouse look deltas inside MouseHandler.turnPlayer. */
@Mixin(MouseHandler.class)
public abstract class SmoothCameraMouseMixin {
	@WrapOperation(method = "turnPlayer(D)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void visualclient$smoothCameraTurn(LocalPlayer player, double x, double y, Operation<Void> original,
			@Local(argsOnly = true) double movementTime) {
		SmoothCamera sc = ModuleHooks.active(SmoothCamera.class);
		if (sc != null) {
			if (sc.isActivelySmoothing()) {
				double[] damped = sc.filter(x, y, movementTime);
				original.call(player, damped[0], damped[1]);
				return;
			}
			if (sc.hasPendingGlide()) {
				double[] glide = sc.filter(0.0, 0.0, movementTime);
				original.call(player, x + glide[0], y + glide[1]);
				return;
			}
			sc.reset();
		}
		original.call(player, x, y);
	}
}
