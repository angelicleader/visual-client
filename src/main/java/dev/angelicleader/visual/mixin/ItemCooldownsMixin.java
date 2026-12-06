package dev.angelicleader.visual.mixin;

import dev.angelicleader.visual.hud.CooldownTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the local player's item cooldowns for the Cooldowns HUD (read-only). */
@Mixin(ItemCooldowns.class)
public abstract class ItemCooldownsMixin {
	@Inject(method = "onCooldownStarted", at = @At("HEAD"))
	private void visualclient$started(Identifier group, int duration, CallbackInfo ci) {
		if (isLocal()) {
			CooldownTracker.started(group, duration);
		}
	}

	@Inject(method = "onCooldownEnded", at = @At("HEAD"))
	private void visualclient$ended(Identifier group, CallbackInfo ci) {
		if (isLocal()) {
			CooldownTracker.ended(group);
		}
	}

	private boolean isLocal() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.player.getCooldowns() == (Object) this;
	}
}
