package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.AspectRatio;
import dev.angelicleader.visual.modules.visuals.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom (camera FOV) and Aspect Ratio (world projection width & FOV offset). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Unique
	private static boolean visualclient$aspectApplicable(AspectRatio ar) {
		Minecraft mc = Minecraft.getInstance();
		if (ar.firstPersonOnly.isEnabled() && mc != null && mc.options != null && !mc.options.getCameraType().isFirstPerson()) {
			return false;
		}
		if (ar.disableWhenZooming.isEnabled()) {
			Zoom zoom = ModuleHooks.active(Zoom.class);
			if (zoom != null && zoom.currentFactor() > 1.05) {
				return false;
			}
		}
		return true;
	}

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void visualclient$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		Zoom zoom = ModuleHooks.active(Zoom.class);
		if (zoom != null) {
			cir.setReturnValue(zoom.applyFov(cir.getReturnValueF()));
		}
	}

	@WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setupPerspective(FFFFF)V"))
	private void visualclient$aspect(Camera camera, float near, float far, float fov, float width, float height, Operation<Void> original) {
		AspectRatio ar = ModuleHooks.active(AspectRatio.class);
		if (ar != null && height > 0 && visualclient$aspectApplicable(ar)) {
			float nativeAspect = width / height;
			width = height * ar.effectiveRatio(nativeAspect);
			fov = ar.adjustedFov(fov);
		}
		original.call(camera, near, far, fov, width, height);
	}

	@ModifyArg(method = "createProjectionMatrixForCulling", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFFZ)Lorg/joml/Matrix4f;"), index = 1)
	private float visualclient$cullAspect(float aspect) {
		AspectRatio ar = ModuleHooks.active(AspectRatio.class);
		if (ar == null || !ar.wideFrustum.isEnabled() || !visualclient$aspectApplicable(ar)) {
			return aspect;
		}
		// a wider projection shows more, so the culling frustum must be at least as wide
		return Math.max(aspect, ar.effectiveRatio(aspect));
	}
}
