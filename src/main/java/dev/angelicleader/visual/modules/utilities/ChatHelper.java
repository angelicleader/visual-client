package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Local chat tweaks: timestamps in front of messages and a longer chat history. Sends nothing. */
public class ChatHelper extends Module {
	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
	public final BoolSetting timestamps = add(new BoolSetting("Timestamps", true));
	public final ModeSetting format = add(new ModeSetting("Time Format", "HH:mm", "HH:mm", "HH:mm:ss").visibleWhen(timestamps::isEnabled));
	public final NumberSetting history = add(new NumberSetting("History", 500, 100, 2000, 50));

	public ChatHelper() {
		super("Chat Helper", "Chat timestamps and a longer history", Category.UTILITIES);
		setDescriptionRu("Время сообщений в чате и длинная история");
		setNameRu("Помощник чата");
	}

	public static String stamp(LocalTime time, boolean seconds) {
		return "[" + time.format(seconds ? HMS : HM) + "] ";
	}

	public Component decorate(Component message) {
		if (!timestamps.isEnabled()) {
			return message;
		}
		return Component.literal(stamp(LocalTime.now(), format.is("HH:mm:ss"))).withStyle(ChatFormatting.GRAY).append(message);
	}

	public int historyLimit() {
		return history.intValue();
	}
}
