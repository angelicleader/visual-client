package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.SelfNametag;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Self Nametag: vanilla never shows the camera entity's name; allow it for your own player in third person. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
	private void visualclient$selfName(LivingEntity entity, double distanceSq, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		SelfNametag sn = ModuleHooks.active(SelfNametag.class);
		if (sn != null && entity == mc.player && entity == mc.getCameraEntity()) {
			CameraType cam = mc.options.getCameraType();
			boolean front = cam == CameraType.THIRD_PERSON_FRONT;
			boolean swimming = entity.isVisuallySwimming() || entity.isFallFlying();
			if (sn.shouldShow(cam.isFirstPerson(), front, mc.gui.hud.isHidden(), entity.isInvisible(),
					entity.isShiftKeyDown(), entity.isPassenger(), swimming, distanceSq)) {
				cir.setReturnValue(true);
			}
		}
	}
}
