package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Local chat tweaks: customizable timestamps, mention highlighting, duplicate tagging, color stripping and longer history. */
public class ChatHelper extends Module {
	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter HM12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ROOT);
	private static final DateTimeFormatter HMS12 = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ROOT);

	public final BoolSetting timestamps = add(new BoolSetting("Timestamps", true));
	public final ModeSetting format = add(new ModeSetting("Time Format", "HH:mm", "HH:mm", "HH:mm:ss", "12h", "12h:ss")
			.visibleWhen(timestamps::isEnabled));
	public final ModeSetting bracketStyle = add(new ModeSetting("Brackets", "Square", "Square", "Round", "Angle", "None")
			.visibleWhen(timestamps::isEnabled));
	public final ModeSetting stampColor = add(new ModeSetting("Timestamp Color", "Gray",
			"Gray", "Dark Gray", "White", "Aqua", "Gold", "Light Purple").visibleWhen(timestamps::isEnabled));
	public final BoolSetting boldStamp = add(new BoolSetting("Bold Timestamp", false)
			.visibleWhen(timestamps::isEnabled));
	public final NumberSetting history = add(new NumberSetting("History", 500, 100, 2000, 50));
	public final BoolSetting stackDuplicates = add(new BoolSetting("Tag Duplicates", false));
	public final BoolSetting stripColors = add(new BoolSetting("Strip Color Codes", false));
	public final BoolSetting highlightMentions = add(new BoolSetting("Highlight Mentions", false));
	public final ModeSetting mentionColor = add(new ModeSetting("Mention Color", "Gold",
			"Gold", "Aqua", "Yellow", "Light Purple", "Green").visibleWhen(highlightMentions::isEnabled));

	private String lastPlainMessage;
	private int consecutiveCount;

	public ChatHelper() {
		super("Chat Helper", "Chat timestamps and a longer history", Category.UTILITIES);
	}

	public static String stamp(LocalTime time, boolean seconds) {
		return "[" + time.format(seconds ? HMS : HM) + "] ";
	}

	/** Formats a timestamp string using the selected format and bracket style. */
	public String formatStamp(LocalTime time) {
		String formatted = switch (format.get()) {
			case "HH:mm:ss" -> time.format(HMS);
			case "12h" -> time.format(HM12);
			case "12h:ss" -> time.format(HMS12);
			default -> time.format(HM);
		};
		return switch (bracketStyle.get()) {
			case "Round" -> "(" + formatted + ") ";
			case "Angle" -> "<" + formatted + "> ";
			case "None" -> formatted + " ";
			default -> "[" + formatted + "] ";
		};
	}

	/** Resolves a named chat color mode to its Minecraft {@link ChatFormatting}. */
	public static ChatFormatting resolveColor(String name) {
		return switch (name) {
			case "Dark Gray" -> ChatFormatting.DARK_GRAY;
			case "White" -> ChatFormatting.WHITE;
			case "Aqua" -> ChatFormatting.AQUA;
			case "Gold" -> ChatFormatting.GOLD;
			case "Yellow" -> ChatFormatting.YELLOW;
			case "Light Purple" -> ChatFormatting.LIGHT_PURPLE;
			case "Green" -> ChatFormatting.GREEN;
			default -> ChatFormatting.GRAY;
		};
	}

	public Component decorate(Component message) {
		if (message == null) {
			return null;
		}
		String plain = ChatAlerts.stripFormatting(message.getString());
		Component body = stripColors.isEnabled() ? Component.literal(plain) : message;

		if (highlightMentions.isEnabled()) {
			Minecraft mc = Minecraft.getInstance();
			String name = mc != null && mc.player != null ? mc.player.getGameProfile().name() : null;
			if (name != null && !name.isBlank()
					&& ChatAlerts.containsWord(plain.toLowerCase(Locale.ROOT), name.toLowerCase(Locale.ROOT))) {
				body = body.copy().withStyle(resolveColor(mentionColor.get()));
			}
		}

		MutableComponent out;
		if (timestamps.isEnabled()) {
			MutableComponent prefix = Component.literal(formatStamp(LocalTime.now())).withStyle(resolveColor(stampColor.get()));
			if (boldStamp.isEnabled()) {
				prefix = prefix.withStyle(ChatFormatting.BOLD);
			}
			out = prefix.append(body);
		} else {
			out = body.copy();
		}

		if (stackDuplicates.isEnabled()) {
			if (plain.equals(lastPlainMessage) && !plain.isBlank()) {
				consecutiveCount++;
				out.append(Component.literal(" (x" + consecutiveCount + ")").withStyle(ChatFormatting.DARK_GRAY));
			} else {
				lastPlainMessage = plain;
				consecutiveCount = 1;
			}
		} else {
			lastPlainMessage = null;
			consecutiveCount = 0;
		}
		return out;
	}

	public int historyLimit() {
		return history.intValue();
	}

	@Override
	protected void onDisable() {
		lastPlainMessage = null;
		consecutiveCount = 0;
	}
}
