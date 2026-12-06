package dev.angelicleader.visual.mixin.visuals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Atmosphere › Weather: rain or snow particles regardless of biome. */
@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {
	@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
	private Biome.Precipitation visualclient$precipitation(ClientLevel level, BlockPos pos, Operation<Biome.Precipitation> original) {
		Biome.Precipitation p = original.call(level, pos);
		Atmosphere atm = ModuleHooks.active(Atmosphere.class);
		return atm != null ? atm.precipitation(p) : p;
	}
}
