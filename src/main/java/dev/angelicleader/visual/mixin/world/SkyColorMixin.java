package dev.angelicleader.visual.mixin.world;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.SkyColor;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sky Color: overrides or tints the extracted client sky color before SkyRenderer draws the sky disc. */
@Mixin(SkyRenderer.class)
public abstract class SkyColorMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V",
			at = @At("RETURN"))
	private void visualclient$skyColor(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
		SkyColor sc = ModuleHooks.active(SkyColor.class);
		if (sc == null) {
			return;
		}
		if (state.skybox == DimensionType.Skybox.OVERWORLD && state.skyColor != null) {
			sc.apply(state);
		} else if (sc.hideEndFlash.isEnabled()) {
			state.endFlashIntensity = 0.0f;
		}
	}
}
