package dev.angelicleader.visual.mixin.utilities;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.Optimization;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimization: FPS cap while the window is unfocused. */
@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {
	@Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
	private void visualclient$unfocused(CallbackInfoReturnable<Integer> cir) {
		Optimization opt = ModuleHooks.active(Optimization.class);
		if (opt != null) {
			cir.setReturnValue(opt.limit(cir.getReturnValueI(), Minecraft.getInstance().getWindow().isFocused()));
		}
	}
}
