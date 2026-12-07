package dev.angelicleader.visual.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.FlatItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Item Spin (FlatItems): customizes dropped item bobbing, spin speed, scale and optional flat orientation. */
@Mixin(ItemEntityRenderer.class)
public abstract class FlatItemsMixin {
	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private void visualclient$itemBobbing(PoseStack poseStack, float x, float y, float z, Operation<Void> original,
			@Local(argsOnly = true) ItemEntityRenderState state) {
		FlatItems fi = ModuleHooks.active(FlatItems.class);
		if (fi != null) {
			float vanillaBob = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.1F + 0.1F;
			y = y - vanillaBob + vanillaBob * fi.bobHeightScale() + fi.verticalOffset();
		}
		original.call(poseStack, x, y, z);
	}

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float visualclient$itemSpin(float ageInTicks, float bobOffset, Operation<Float> original) {
		FlatItems fi = ModuleHooks.active(FlatItems.class);
		return fi != null ? fi.computeSpin(ageInTicks, bobOffset) : original.call(ageInTicks, bobOffset);
	}

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"))
	private void visualclient$itemScaleAndFlat(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
			ItemClusterRenderState state, RandomSource random, AABB box, Operation<Void> original) {
		FlatItems fi = ModuleHooks.active(FlatItems.class);
		if (fi != null) {
			if (fi.isLayFlat()) {
				poseStack.rotateDegrees(Axis.XP, fi.flatTiltDegrees());
			}
			float s = fi.itemScale();
			if (s != 1.0f) {
				poseStack.scale(s, s, s);
			}
		}
		original.call(poseStack, collector, lightCoords, state, random, box);
	}
}
