package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Atmosphere › Weather: rain/thunder level as seen by the client level only (never the integrated server). */
@Mixin(Level.class)
public abstract class LevelMixin {
	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void visualclient$rain(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) {
			Atmosphere atm = ModuleHooks.active(Atmosphere.class);
			if (atm != null && atm.rainLevel() >= 0) {
				cir.setReturnValue(atm.rainLevel());
			}
		}
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void visualclient$thunder(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) {
			Atmosphere atm = ModuleHooks.active(Atmosphere.class);
			if (atm != null && atm.thunderLevel() >= 0) {
				cir.setReturnValue(atm.thunderLevel() * Math.max(0f, atm.rainLevel()));
			}
		}
	}
}
