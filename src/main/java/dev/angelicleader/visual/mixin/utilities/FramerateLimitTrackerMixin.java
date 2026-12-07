package dev.angelicleader.visual.mixin.utilities;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.Optimization;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimization: FPS cap while unfocused, minimized, in menus, or idle. */
@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {
	@Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
	private void visualclient$unfocused(CallbackInfoReturnable<Integer> cir) {
		Optimization opt = ModuleHooks.active(Optimization.class);
		if (opt != null) {
			Minecraft mc = Minecraft.getInstance();
			boolean focused = mc.getWindow().isFocused();
			boolean minimized = mc.getWindow().isIconified();
			boolean inMenu = mc.gui != null && mc.gui.screen() != null;
			boolean idle = opt.isIdleNow(System.currentTimeMillis());
			cir.setReturnValue(opt.limit(cir.getReturnValueI(), focused, minimized, inMenu, idle));
		}
	}
}
