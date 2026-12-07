package dev.angelicleader.visual.mixin.extra;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.LowShield;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shield Tweaks: lowers raised shield offset, tilts/scales or hides idle shield in first person. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class LowShieldMixin {
	@WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void visualclient$lowShield(
			ItemStackRenderState renderState,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int packedOverlay,
			int outlineColor,
			Operation<Void> original,
			@Local(argsOnly = true) PlayerRenderState playerState,
			@Local(argsOnly = true) FirstPersonHandsAndItemsRenderState state,
			@Local(argsOnly = true) InteractionHand hand,
			@Local(argsOnly = true) ItemStack stack) {
		LowShield ls = ModuleHooks.active(LowShield.class);
		if (ls == null || !(stack.getItem() instanceof ShieldItem)) {
			original.call(renderState, poseStack, collector, packedLight, packedOverlay, outlineColor);
			return;
		}
		boolean blocking = playerState.avatarRenderState != null
				&& playerState.avatarRenderState.isUsingItem
				&& state.useItemRemainingTicks > 0
				&& playerState.avatarRenderState.useItemHand == hand;
		if (ls.shouldHide(hand, blocking)) {
			return;
		}
		poseStack.pushPose();
		ls.applyTransform(poseStack, hand, blocking);
		original.call(renderState, poseStack, collector, packedLight, packedOverlay, outlineColor);
		poseStack.popPose();
	}
}
