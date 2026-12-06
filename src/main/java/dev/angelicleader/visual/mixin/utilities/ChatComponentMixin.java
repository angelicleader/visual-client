package dev.angelicleader.visual.mixin.utilities;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat Helper: timestamps and longer history (local display only). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component visualclient$timestamp(Component contents) {
		ChatHelper ch = ModuleHooks.active(ChatHelper.class);
		return ch != null ? ch.decorate(contents) : contents;
	}

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
	private int visualclient$history(int original) {
		ChatHelper ch = ModuleHooks.active(ChatHelper.class);
		return ch != null ? ch.historyLimit() : original;
	}
}
