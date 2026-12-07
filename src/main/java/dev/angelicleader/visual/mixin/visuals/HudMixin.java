package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render Tweaks: vignette, pumpkin / powder snow overlays, portal and nausea overlays. */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
	private void visualclient$vignette(GuiGraphicsExtractor graphics, Entity camera, CallbackInfo ci) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt != null && rt.vignette.isEnabled()) {
			ci.cancel();
		}
	}

	@WrapWithCondition(method = "extractCameraOverlays", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V"))
	private boolean visualclient$textureOverlay(Hud hud, GuiGraphicsExtractor graphics, Identifier texture, float alpha) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt == null) {
			return true;
		}
		boolean snow = texture.getPath().contains("powder_snow");
		return snow ? !rt.powderSnow.isEnabled() : !rt.pumpkin.isEnabled();
	}

	@WrapWithCondition(method = "extractCameraOverlays", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractPortalOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V"))
	private boolean visualclient$portalOverlay(Hud hud, GuiGraphicsExtractor graphics, float strength) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt == null || !rt.hidePortal();
	}

	@WrapWithCondition(method = "extractCameraOverlays", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractConfusionOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V"))
	private boolean visualclient$confusionOverlay(Hud hud, GuiGraphicsExtractor graphics, float strength) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt == null || !rt.hideNausea();
	}
}
