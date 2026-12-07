package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Render Tweaks: hurt-cam strength and nausea/portal wobble; Hand Animations: hand bob. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
	private double visualclient$hurtCam(double original) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt != null ? original * rt.hurtCamScale() : original;
	}

	@ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F"))
	private float visualclient$noNauseaWobble(float original) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt != null && rt.hideNausea() ? 0f : original;
	}

	@ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;portalEffectIntensity:F"))
	private float visualclient$noPortalWobble(float original) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt != null && rt.hidePortal() ? 0f : original;
	}

	@ModifyExpressionValue(method = "renderItemInHand", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;bobView:Z"))
	private boolean visualclient$handBob(boolean original) {
		HandAnimations ha = ModuleHooks.active(HandAnimations.class);
		return ha != null ? original && ha.handBob.isEnabled() : original;
	}
}
