package dev.angelicleader.visual.mixin.world;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.CloudTweaks;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.oit.OitRenderPassProvider;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cloud Tweaks: hides clouds or adjusts their height and ARGB color on both regular and OIT render paths. */
@Mixin(CloudRenderer.class)
public abstract class CloudTweaksMixin {
	@Inject(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), cancellable = true)
	private void visualclient$hidePrepare(int cloudColor, CloudStatus status, float cloudHeight, int cloudRange,
			Vec3 cameraPos, long gameTime, float partialTicks, CallbackInfo ci) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		if (ct != null && ct.hidesClouds()) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int visualclient$cloudColor(int cloudColor) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustColor(cloudColor) : cloudColor;
	}

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private CloudStatus visualclient$cloudStatusPrepare(CloudStatus status) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustStatus(status) : status;
	}

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float visualclient$cloudHeight(float cloudHeight) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustHeight(cloudHeight) : cloudHeight;
	}

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int visualclient$cloudRange(int cloudRange) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustRange(cloudRange) : cloudRange;
	}

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private long visualclient$cloudDrift(long gameTime) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustGameTime(gameTime) : gameTime;
	}

	@ModifyVariable(method = "render(Lnet/minecraft/client/CloudStatus;Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private CloudStatus visualclient$cloudStatusRender(CloudStatus status) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustStatus(status) : status;
	}

	@ModifyVariable(method = "renderOit(Lnet/minecraft/client/CloudStatus;Lnet/minecraft/client/renderer/oit/OitStage;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lnet/minecraft/client/renderer/oit/OitRenderPassProvider$Parameters;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private CloudStatus visualclient$cloudStatusRenderOit(CloudStatus status) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		return ct != null ? ct.adjustStatus(status) : status;
	}

	@Inject(method = "render(Lnet/minecraft/client/CloudStatus;Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
			at = @At("HEAD"), cancellable = true)
	private void visualclient$hideRender(CloudStatus status, RenderPass pass, CallbackInfo ci) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		if (ct != null && ct.hidesClouds()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderOit(Lnet/minecraft/client/CloudStatus;Lnet/minecraft/client/renderer/oit/OitStage;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lnet/minecraft/client/renderer/oit/OitRenderPassProvider$Parameters;)V",
			at = @At("HEAD"), cancellable = true)
	private void visualclient$hideRenderOit(CloudStatus status, OitStage stage, GpuTextureView depthView,
			OitRenderPassProvider.Parameters params, CallbackInfo ci) {
		CloudTweaks ct = ModuleHooks.active(CloudTweaks.class);
		if (ct != null && ct.hidesClouds()) {
			ci.cancel();
		}
	}
}
