package dev.angelicleader.visual.mixin.world;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.ScreenshotPlus;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

/** Screenshot Plus: wraps Screenshot.grab's result callback to show a Pulse toast and play a camera cue. */
@Mixin(Screenshot.class)
public abstract class ScreenshotPlusMixin {
	@ModifyVariable(method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static Consumer<Component> visualclient$screenshotCallback(Consumer<Component> original) {
		return component -> {
			ScreenshotPlus sp = ModuleHooks.active(ScreenshotPlus.class);
			if (sp != null) {
				sp.onScreenshotResult(component);
				if (sp.hideChatMessage.isEnabled()) {
					return;
				}
			}
			if (original != null) {
				original.accept(component);
			}
		};
	}
}
