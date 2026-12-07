package dev.angelicleader.visual.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.SoundMuffler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sound Muffler: mutes or attenuates selected ambient and mob sounds in SoundEngine. */
@Mixin(SoundEngine.class)
public abstract class SoundMufflerMixin {
	@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At("HEAD"), cancellable = true)
	private void visualclient$muteSound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		SoundMuffler sm = ModuleHooks.active(SoundMuffler.class);
		if (sm != null && sm.volumeMultiplier(sound) <= 0.0f) {
			cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
		}
	}

	@WrapOperation(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
	private float visualclient$attenuatePlayVolume(SoundEngine self, float volume, SoundSource source,
			Operation<Float> original, @Local(argsOnly = true) SoundInstance sound) {
		float base = original.call(self, volume, source);
		SoundMuffler sm = ModuleHooks.active(SoundMuffler.class);
		return sm != null ? base * sm.volumeMultiplier(sound) : base;
	}

	@Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F",
			at = @At("RETURN"), cancellable = true)
	private void visualclient$attenuateTickingVolume(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
		SoundMuffler sm = ModuleHooks.active(SoundMuffler.class);
		if (sm != null) {
			float mult = sm.volumeMultiplier(sound);
			if (mult < 1.0f) {
				cir.setReturnValue(cir.getReturnValueF() * mult);
			}
		}
	}
}
