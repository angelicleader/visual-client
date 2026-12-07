package dev.angelicleader.visual.mixin.extra;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.LowShield;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shield Tweaks: lowers raised shield vertical offset and scales first-person shield rendering. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class LowShieldMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void visualclient$lowShield(
			PlayerRenderState playerState,
			FirstPersonHandsAndItemsRenderState state,
			float partialTicks,
			float xRot,
			InteractionHand hand,
			float attack,
			ItemStack stack,
			float inverseArmHeight,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int light,
			CallbackInfo ci) {
		LowShield ls = ModuleHooks.active(LowShield.class);
		if (ls == null || !(stack.getItem() instanceof ShieldItem)) {
			return;
		}
		boolean blocking = playerState.avatarRenderState != null
				&& playerState.avatarRenderState.isUsingItem
				&& state.useItemRemainingTicks > 0
				&& playerState.avatarRenderState.useItemHand == hand;
		ls.applyTransform(poseStack, blocking);
	}
}
