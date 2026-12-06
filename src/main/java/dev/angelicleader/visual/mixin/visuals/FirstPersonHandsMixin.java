package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CustomHand;
import dev.angelicleader.visual.modules.visuals.HandAnimations;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Hand (offset/scale per hand) and Hand Animations (swing style, hand inertia). */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsMixin {
	@WrapOperation(method = "submitHandsWithItems", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private void visualclient$customHand(FirstPersonHandsAndItemsRenderer self, PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
			float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack,
			SubmitNodeCollector collector, int light, Operation<Void> original) {
		CustomHand ch = ModuleHooks.active(CustomHand.class);
		if (ch == null) {
			original.call(self, playerState, state, partialTicks, xRot, hand, attack, stack, inverseArmHeight, poseStack, collector, light);
			return;
		}
		poseStack.pushPose();
		ch.apply(poseStack, hand);
		original.call(self, playerState, state, partialTicks, xRot, hand, attack, stack, inverseArmHeight, poseStack, collector, light);
		poseStack.popPose();
	}

	@ModifyConstant(method = "submitHandsWithItems", constant = @Constant(floatValue = 0.1F))
	private float visualclient$inertia(float original) {
		HandAnimations ha = ModuleHooks.active(HandAnimations.class);
		return ha != null ? original * ha.inertiaScale() : original;
	}

	@Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
	private void visualclient$swingStyle(PoseStack poseStack, HumanoidArm arm, float attackValue, CallbackInfo ci) {
		HandAnimations ha = ModuleHooks.active(HandAnimations.class);
		if (ha != null && ha.applyAttack(poseStack, arm, attackValue)) {
			ci.cancel();
		}
	}
}
