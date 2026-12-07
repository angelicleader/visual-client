package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.NoFluid;
import dev.angelicleader.visual.modules.visuals.RenderTweaks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render Tweaks: fire (low / hidden / blue), water, in-wall overlay and totem animation; No Fluid: water overlay. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@Unique
	private static final SpriteId VISUALCLIENT$SOUL_FIRE = Sheets.BLOCKS_MAPPER.defaultNamespaceApply("soul_fire_1");

	@WrapWithCondition(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;submitBlockSprite(Lnet/minecraft/resources/Identifier;FFFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private boolean visualclient$inWall(Identifier atlas, float u0, float v0, float u1, float v1, PoseStack poseStack, SubmitNodeCollector collector, int color) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return rt == null || !rt.inWall.isEnabled();
	}

	@WrapWithCondition(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;submitWater(Lnet/minecraft/client/renderer/state/level/PlayerRenderState$WaterOverlay;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
	private boolean visualclient$water(PlayerRenderState.WaterOverlay overlay, PoseStack poseStack, SubmitNodeCollector collector) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		NoFluid nf = ModuleHooks.active(NoFluid.class);
		return !(rt != null && rt.water.isEnabled() || nf != null && nf.overlay.isEnabled());
	}

	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/resources/model/sprite/SpriteGetter;get(Lnet/minecraft/client/resources/model/sprite/SpriteId;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
	private TextureAtlasSprite visualclient$blueFire(SpriteGetter sprites, SpriteId id, Operation<TextureAtlasSprite> original) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		return original.call(sprites, rt != null && rt.blueFire.isEnabled() ? VISUALCLIENT$SOUL_FIRE : id);
	}

	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;submitFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V"))
	private void visualclient$fire(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, Operation<Void> original) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt == null || rt.fire.is("Vanilla")) {
			float scale = rt != null ? rt.fireScaleFactor() : 1.0F;
			if (Math.abs(scale - 1.0F) > 1e-4F) {
				poseStack.pushPose();
				poseStack.scale(scale, scale, 1.0F);
				original.call(poseStack, collector, sprite);
				poseStack.popPose();
			} else {
				original.call(poseStack, collector, sprite);
			}
		} else if (rt.fire.is("Low")) {
			float scale = rt.fireScaleFactor();
			poseStack.pushPose();
			poseStack.translate(0.0F, -rt.fireHeight.floatValue(), 0.0F);
			if (Math.abs(scale - 1.0F) > 1e-4F) {
				poseStack.scale(scale, scale, 1.0F);
			}
			original.call(poseStack, collector, sprite);
			poseStack.popPose();
		}
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
	private void visualclient$totem(CallbackInfo ci) {
		RenderTweaks rt = ModuleHooks.active(RenderTweaks.class);
		if (rt != null && rt.totem.isEnabled()) {
			ci.cancel();
		}
	}
}
