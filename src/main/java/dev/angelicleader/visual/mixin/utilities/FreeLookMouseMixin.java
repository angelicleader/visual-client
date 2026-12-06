package dev.angelicleader.visual.mixin.utilities;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.FreeLook;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Free Look: while active, mouse movement turns the camera instead of the player. */
@Mixin(MouseHandler.class)
public abstract class FreeLookMouseMixin {
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void visualclient$freeLookTurn(LocalPlayer player, double x, double y, Operation<Void> original) {
		FreeLook fl = ModuleHooks.active(FreeLook.class);
		if (fl != null && fl.isActive()) {
			fl.turn(x, y);
		} else {
			original.call(player, x, y);
		}
	}
}
