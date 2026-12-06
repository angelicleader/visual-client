package dev.angelicleader.visual.mixin;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.config.BootstrapPrefs;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One-time switch of the vanilla "Graphics API" option from Default to Prefer Vulkan, right before the game reads
 * it to choose its backend. Vanilla still falls back to OpenGL if Vulkan fails, and a later manual choice wins.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {
	@Shadow
	@Final
	private OptionInstance<PreferredGraphicsApi> preferredGraphicsBackend;

	@Inject(method = "load", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;preferredGraphicsBackendFromStartup:Lnet/minecraft/client/PreferredGraphicsApi;", opcode = org.objectweb.asm.Opcodes.PUTFIELD))
	private void visualclient$preferVulkan(CallbackInfo ci) {
		BootstrapPrefs prefs = VisualClient.bootstrapPrefs();
		if (prefs.shouldApplyVulkan()) {
			if (preferredGraphicsBackend.get() == PreferredGraphicsApi.DEFAULT) {
				preferredGraphicsBackend.set(PreferredGraphicsApi.VULKAN);
				VisualClient.LOGGER.info("[Visual] Graphics API set to Prefer Vulkan (one-time; change it in Video Settings)");
			}
			prefs.markVulkanApplied();
		}
	}
}
