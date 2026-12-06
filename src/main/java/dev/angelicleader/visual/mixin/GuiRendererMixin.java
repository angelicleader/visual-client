package dev.angelicleader.visual.mixin;

import dev.angelicleader.visual.render.HudBlur;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the shared HUD backdrop blur right before the GUI is drawn (the main target then holds the world only). */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
	@Inject(method = "draw", at = @At("HEAD"))
	private void visualclient$hudBlur(CallbackInfo ci) {
		HudBlur.process();
	}
}
