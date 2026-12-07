package dev.angelicleader.visual.mixin.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.VisualsUtilBatch;
import dev.angelicleader.visual.modules.VisualsWorldBatch;
import dev.angelicleader.visual.modules.visuals.BlockOverlay;
import dev.angelicleader.visual.modules.visuals.ChinaHat;
import dev.angelicleader.visual.modules.visuals.Trails;
import dev.angelicleader.visual.modules.visuals.Visuals3dBatch;
import dev.angelicleader.visual.modules.visuals.VisualsFxBatch;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block Overlay (replaces the vanilla outline) and the world-space hook for China Hat and Trails. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
	private void visualclient$blockOverlay(PoseStack poseStack, SubmitNodeCollector collector, LevelRenderState levelState, CallbackInfo ci) {
		BlockOverlay bo = ModuleHooks.active(BlockOverlay.class);
		BlockOutlineRenderState state = levelState.blockOutlineRenderState;
		if (bo == null || state == null) {
			return;
		}
		Vec3 cam = levelState.cameraRenderState.pos;
		BlockPos pos = state.pos();
		poseStack.pushPose();
		poseStack.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
		bo.submit(poseStack, collector, state);
		poseStack.popPose();
		ci.cancel();
	}

	@Inject(method = "submitFeatures", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;finalizeGizmoCollection()V"))
	private void visualclient$worldVisuals(LevelRenderState levelState, SubmitNodeCollector collector, boolean renderOutline, CallbackInfo ci) {
		ChinaHat hat = ModuleHooks.active(ChinaHat.class);
		if (hat != null) {
			hat.submit(collector, levelState.cameraRenderState);
		}
		Trails trails = ModuleHooks.active(Trails.class);
		if (trails != null) {
			trails.submit(collector, levelState.cameraRenderState);
		}
		Visuals3dBatch.submitWorld(collector, levelState.cameraRenderState);
		VisualsFxBatch.submitWorld(collector, levelState.cameraRenderState);
		VisualsUtilBatch.submitWorld(collector, levelState.cameraRenderState);
		VisualsWorldBatch.submitWorld(collector, levelState.cameraRenderState);
	}
}
