package dev.angelicleader.visual.mixin.utilities;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.FreeLook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Free Look: the camera takes its own yaw/pitch instead of the entity's while the key is held. */
@Mixin(Camera.class)
public abstract class FreeLookCameraMixin {
	@WrapOperation(method = "alignWithEntity", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0),
			@At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1)})
	private void visualclient$freeLook(Camera camera, float yRot, float xRot, Operation<Void> original) {
		FreeLook fl = ModuleHooks.active(FreeLook.class);
		if (fl != null && fl.update()) {
			original.call(camera, fl.yaw(), fl.pitch());
		} else {
			if (fl == null) {
				FreeLook any = dev.angelicleader.visual.VisualClient.get() == null ? null : dev.angelicleader.visual.VisualClient.get().modules().get(FreeLook.class);
				if (any != null && any.isActive()) {
					any.update();
				}
			}
			original.call(camera, yRot, xRot);
		}
	}
}
