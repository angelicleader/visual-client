package dev.angelicleader.visual.mixin.extra;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Camera Tweaks: custom third-person camera distance and optional No Camera Clip. */
@Mixin(Camera.class)
public abstract class CameraTweaksMixin {
	@WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
	private float visualclient$cameraTweaks(Camera self, float vanillaDistance, Operation<Float> original) {
		CameraTweaks ct = ModuleHooks.active(CameraTweaks.class);
		if (ct == null) {
			return original.call(self, vanillaDistance);
		}
		float targetDistance = ct.desiredDistance();
		if (ct.isNoClip()) {
			return targetDistance;
		}
		return original.call(self, targetDistance);
	}
}
