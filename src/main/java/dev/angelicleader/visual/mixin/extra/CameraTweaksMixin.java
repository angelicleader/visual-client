package dev.angelicleader.visual.mixin.extra;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CameraTweaks;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera Tweaks: custom third-person camera distance, shoulder/height offsets, smooth transitions, and optional No Camera Clip. */
@Mixin(Camera.class)
public abstract class CameraTweaksMixin {
	@Shadow
	protected abstract void move(float forward, float up, float left);

	@WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
	private float visualclient$cameraTweaks(Camera self, float vanillaDistance, Operation<Float> original) {
		CameraTweaks ct = ModuleHooks.active(CameraTweaks.class);
		if (ct == null) {
			return original.call(self, vanillaDistance);
		}
		Minecraft mc = Minecraft.getInstance();
		boolean frontView = mc != null && mc.options != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
		boolean riding = mc != null && mc.player != null && mc.player.isPassenger();
		boolean sneaking = mc != null && mc.player != null && mc.player.isShiftKeyDown();
		float desired = ct.desiredDistance(frontView, riding);
		float resolved = ct.isNoClip(sneaking) ? desired : original.call(self, desired);
		return ct.smoothDistance(resolved);
	}

	@Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0, shift = At.Shift.AFTER))
	private void visualclient$cameraOffsets(float partialTicks, CallbackInfo ci) {
		CameraTweaks ct = ModuleHooks.active(CameraTweaks.class);
		if (ct == null) {
			return;
		}
		float ox = ct.offsetX.floatValue();
		float oy = ct.offsetY.floatValue();
		if (Math.abs(ox) > 1e-4f || Math.abs(oy) > 1e-4f) {
			this.move(0.0f, oy, ox);
		}
	}
}
