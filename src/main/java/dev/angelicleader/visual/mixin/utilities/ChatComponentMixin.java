package dev.angelicleader.visual.mixin.utilities;

import dev.angelicleader.visual.modules.ModuleHooks;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.utilities.ChatHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat Helper (timestamps, mention highlights, longer history) and Name Protect (optional local chat scrubbing). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component visualclient$timestamp(Component contents) {
		Component current = contents;
		NameProtect np = ModuleHooks.active(NameProtect.class);
		if (np != null && np.protectChat.isEnabled() && current != null) {
			Minecraft mc = Minecraft.getInstance();
			String realName = mc != null && mc.player != null
					? mc.player.getGameProfile().name()
					: (mc != null && mc.getUser() != null ? mc.getUser().getName() : null);
			if (realName != null && !realName.isBlank()) {
				String raw = current.getString();
				String scrubbed = np.scrubText(raw, realName);
				if (!scrubbed.equals(raw)) {
					current = Component.literal(scrubbed).setStyle(current.getStyle());
				}
			}
		}
		ChatHelper ch = ModuleHooks.active(ChatHelper.class);
		return ch != null ? ch.decorate(current) : current;
	}

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
	private int visualclient$history(int original) {
		ChatHelper ch = ModuleHooks.active(ChatHelper.class);
		return ch != null ? ch.historyLimit() : original;
	}
}
