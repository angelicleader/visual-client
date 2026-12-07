package dev.angelicleader.visual.modules.client;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;

import java.util.regex.Pattern;

/** Hides your real nickname across the client HUD, window title, and optionally local chat (handy for recording). */
public class NameProtect extends Module {
	public final ModeSetting maskStyle = add(new ModeSetting("Mask Style", "Alias", "Alias", "Asterisks", "Initials", "Redacted"));
	public final ModeSetting alias = add(new ModeSetting("Alias", "You", "You", "Player", "Hidden", "Streamer", "Anonymous", "Steve")
			.visibleWhen(() -> maskStyle.is("Alias")));
	public final BoolSetting wrapBrackets = add(new BoolSetting("Wrap in Brackets", false));
	public final BoolSetting protectHud = add(new BoolSetting("Protect HUD", true));
	public final BoolSetting protectTitle = add(new BoolSetting("Protect Window Title", true));
	public final BoolSetting protectChat = add(new BoolSetting("Scrub Local Chat", false));
	public final BoolSetting caseInsensitive = add(new BoolSetting("Case-Insensitive Match", true)
			.visibleWhen(protectChat::isEnabled));

	public NameProtect() {
		super("Name Protect", "Hides your nickname in the client HUD", Category.UTILITIES);
	}

	/** Masks a standalone player name according to the configured style. */
	public String mask(String name) {
		String raw = name == null ? "" : name;
		String masked = switch (maskStyle.get()) {
			case "Asterisks" -> "*".repeat(Math.max(3, raw.length()));
			case "Initials" -> raw.isEmpty() ? "***" : raw.charAt(0) + "***";
			case "Redacted" -> "REDACTED";
			default -> alias.get();
		};
		return wrapBrackets.isEnabled() ? "[" + masked + "]" : masked;
	}

	public String apply(String name) {
		return isEnabled() && protectHud.isEnabled() ? mask(name) : name;
	}

	/** Applies name protection for the window title when enabled. */
	public String applyTitle(String name) {
		return isEnabled() && protectTitle.isEnabled() ? mask(name) : name;
	}

	/** Replaces occurrences of {@code realName} inside a chat text string when Scrub Local Chat is enabled. */
	public String scrubText(String text, String realName) {
		if (!isEnabled() || !protectChat.isEnabled() || text == null || realName == null || realName.isBlank()) {
			return text;
		}
		int flags = caseInsensitive.isEnabled() ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE : 0;
		Pattern p = Pattern.compile(Pattern.quote(realName), flags);
		return p.matcher(text).replaceAll(java.util.regex.Matcher.quoteReplacement(mask(realName)));
	}
}
