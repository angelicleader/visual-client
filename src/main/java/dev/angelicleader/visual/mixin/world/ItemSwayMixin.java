package dev.angelicleader.visual.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.ItemSway;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Sway: smooth delayed first-person hand inertia and directional tilt while looking around. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemSwayMixin {
	@Inject(method = "submitHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V",
			at = @At("HEAD"))
	private void visualclient$updateItemSway(float partialTicks, PoseStack poseStack, SubmitNodeCollector collector,
			PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
		ItemSway sway = ModuleHooks.active(ItemSway.class);
		if (sway != null && playerState.avatarRenderState != null && state.handRenderSelection != null) {
			sway.update(state.viewXRot, state.viewYRot);
		}
	}

	@WrapOperation(method = "submitHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private void visualclient$applyItemSway(FirstPersonHandsAndItemsRenderer self, PlayerRenderState playerState,
			FirstPersonHandsAndItemsRenderState state, float partialTicks, float xRot, InteractionHand hand,
			float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector collector,
			int light, Operation<Void> original) {
		ItemSway sway = ModuleHooks.active(ItemSway.class);
		if (sway == null) {
			original.call(self, playerState, state, partialTicks, xRot, hand, attack, stack, inverseArmHeight, poseStack, collector, light);
			return;
		}
		poseStack.pushPose();
		sway.apply(poseStack, hand);
		original.call(self, playerState, state, partialTicks, xRot, hand, attack, stack, inverseArmHeight, poseStack, collector, light);
		poseStack.popPose();
	}
}
