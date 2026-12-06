package dev.angelicleader.visual.mixin.visuals;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.visuals.Atmosphere;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Atmosphere › Time: the client's clocks (sky, light, timelines) read a client-side time; the stored value is untouched. */
@Mixin(ClientClockManager.ClientClockInstance.class)
public abstract class ClientClockInstanceMixin {
	@Shadow
	private long totalTicks;

	@Inject(method = "totalTicks", at = @At("HEAD"), cancellable = true)
	private void visualclient$time(CallbackInfoReturnable<Long> cir) {
		Atmosphere a = ModuleHooks.active(Atmosphere.class);
		if (a != null) {
			cir.setReturnValue(a.mapClock(this.totalTicks));
		}
	}
}
