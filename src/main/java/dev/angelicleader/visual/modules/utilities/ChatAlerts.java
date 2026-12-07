package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Watches incoming client chat messages and raises a Pulse notification + optional chime sound
 * when your username, preset alert phrases or custom keywords appear.
 */
public class ChatAlerts extends Module {
	private static final Pattern FORMATTING_CODES = Pattern.compile("§[0-9a-fk-orA-FK-OR]");
	private static final List<String> WHISPER_KEYWORDS = List.of("whispers to you", "[msg]", "-> me]", "-> you]", "(from ");
	private static final List<String> INVITE_KEYWORDS = List.of("invited you", "party invite", "duel request", "trade request", "wants to trade");
	private static final List<String> SERVER_KEYWORDS = List.of("[announcement]", "server restart", "restarting in", "giveaway", "[broadcast]");
	private static final List<String> DEATH_KEYWORDS = List.of("was slain by", "was shot by", "blew up", "fell from a high place", "hit the ground too hard");
	private static final List<String> TRADE_KEYWORDS = List.of("[auction]", "sold your", "outbid", "received $", "paid you");

	public final BoolSetting matchUsername = add(new BoolSetting("Own Username", true));
	public final BoolSetting matchWhispers = add(new BoolSetting("Whispers / DMs", true));
	public final BoolSetting matchInvites = add(new BoolSetting("Party / Invites", false));
	public final BoolSetting matchServerAlerts = add(new BoolSetting("Server Alerts", false));
	public final BoolSetting matchDeathMessages = add(new BoolSetting("Death Messages", false));
	public final BoolSetting matchTradeAuction = add(new BoolSetting("Trade / Auction", false));
	public final BoolSetting ignoreOwnMessages = add(new BoolSetting("Ignore Own Messages", true));
	public final BoolSetting onlyWhenUnfocused = add(new BoolSetting("Only When Unfocused", false));
	public final NumberSetting cooldown = add(new NumberSetting("Cooldown", 3.0, 0.0, 30.0, 0.5, "s"));
	public final BoolSetting playChime = add(new BoolSetting("Play Chime", true));
	public final ModeSetting soundStyle = add(new ModeSetting("Alert Sound", "Chime", "Chime", "Bell", "Pling", "Orb", "Amethyst")
			.visibleWhen(playChime::isEnabled));
	public final NumberSetting chimePitch = add(new NumberSetting("Chime Pitch", 1.2, 0.5, 2.0, 0.1)
			.visibleWhen(playChime::isEnabled));
	public final NumberSetting chimeVolume = add(new NumberSetting("Alert Volume", 80, 10, 100, 5, "%")
			.visibleWhen(playChime::isEnabled));
	public final BoolSetting showToast = add(new BoolSetting("Show Toast", true));
	public final NumberSetting toastDuration = add(new NumberSetting("Toast Duration", 3.5, 1.0, 8.0, 0.5, "s")
			.visibleWhen(showToast::isEnabled));
	public final NumberSetting previewLength = add(new NumberSetting("Preview Length", 54, 24, 120, 6)
			.visibleWhen(showToast::isEnabled));

	private final List<String> customKeywords = new CopyOnWriteArrayList<>();
	private long lastAlertMs = Long.MIN_VALUE / 4;

	public ChatAlerts() {
		super("Chat Alerts", "Notify and chime when your name or alert keywords appear in chat", Category.UTILITIES);
	}

	public void addKeyword(String keyword) {
		if (keyword != null && !keyword.isBlank()) {
			String trimmed = keyword.trim();
			for (String existing : customKeywords) {
				if (existing.equalsIgnoreCase(trimmed)) {
					return;
				}
			}
			customKeywords.add(trimmed);
		}
	}

	public boolean removeKeyword(String keyword) {
		if (keyword == null) {
			return false;
		}
		String trimmed = keyword.trim();
		return customKeywords.removeIf(k -> k.equalsIgnoreCase(trimmed));
	}

	public void setCustomKeywords(Collection<String> keywords) {
		customKeywords.clear();
		if (keywords != null) {
			for (String kw : keywords) {
				addKeyword(kw);
			}
		}
	}

	public List<String> getCustomKeywords() {
		return Collections.unmodifiableList(customKeywords);
	}

	public void resetCooldown() {
		lastAlertMs = Long.MIN_VALUE / 4;
	}

	/** Handles an incoming chat or system message on the Minecraft client. */
	public void onIncomingMessage(String rawText, @Nullable String senderName) {
		if (!isEnabled() || rawText == null || rawText.isBlank()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		String playerName = resolveLocalPlayerName(mc);
		String clean = stripFormatting(rawText);
		String matched = evaluate(clean, playerName, senderName, System.currentTimeMillis());
		if (matched == null) {
			return;
		}
		if (mc != null) {
			mc.execute(() -> dispatchAlert(mc, matched, clean));
		}
	}

	private void dispatchAlert(Minecraft mc, String matched, String cleanMessage) {
		if (onlyWhenUnfocused.isEnabled() && mc.getWindow() != null && mc.getWindow().isFocused()) {
			return;
		}
		if (showToast.isEnabled()) {
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				int maxLen = Math.max(12, previewLength.intValue());
				String preview = cleanMessage.length() > maxLen ? cleanMessage.substring(0, maxLen - 3) + "..." : cleanMessage;
				long durationMs = Math.round(toastDuration.get() * 1000.0);
				vc.notifications().push("Chat Alert (" + matched + ")", preview, Notification.Type.INFO, durationMs);
			}
		}
		if (playChime.isEnabled() && mc.getSoundManager() != null) {
			SoundEvent event = switch (soundStyle.get()) {
				case "Bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
				case "Pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
				case "Orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
				case "Amethyst" -> SoundEvents.AMETHYST_BLOCK_CHIME;
				default -> SoundEvents.NOTE_BLOCK_CHIME.value();
			};
			mc.getSoundManager().play(SimpleSoundInstance.forUI(event, chimePitch.floatValue(), chimeVolume.floatValue() / 100.0f));
		}
	}

	/**
	 * Pure-Java evaluation of an incoming chat line against username, custom keywords, presets,
	 * ignore-own-messages and cooldown. Returns the matched trigger label, or {@code null} if ignored/unmatched.
	 */
	public @Nullable String evaluate(String rawText, @Nullable String playerName, @Nullable String senderName, long nowMs) {
		if (rawText == null || rawText.isBlank()) {
			return null;
		}
		String clean = stripFormatting(rawText).trim();
		if (clean.isEmpty()) {
			return null;
		}
		if (ignoreOwnMessages.isEnabled() && isOwnMessage(clean, playerName, senderName)) {
			return null;
		}
		String trigger = findMatchedTrigger(clean, playerName);
		if (trigger == null) {
			return null;
		}
		long cooldownMs = Math.round(cooldown.get() * 1000.0);
		if (cooldownMs > 0 && nowMs - lastAlertMs < cooldownMs) {
			return null;
		}
		lastAlertMs = nowMs;
		return trigger;
	}

	/** Returns the first matching alert trigger label, or null when nothing matches. */
	public @Nullable String findMatchedTrigger(String cleanMessage, @Nullable String playerName) {
		String lower = cleanMessage.toLowerCase(Locale.ROOT);
		if (matchUsername.isEnabled() && playerName != null && !playerName.isBlank()) {
			String body = stripOwnSenderPrefix(cleanMessage, playerName).toLowerCase(Locale.ROOT);
			if (containsWord(body, playerName.toLowerCase(Locale.ROOT))) {
				return playerName;
			}
		}
		for (String kw : customKeywords) {
			String lkw = kw.toLowerCase(Locale.ROOT);
			if (containsWord(lower, lkw)) {
				return kw;
			}
		}
		if (matchWhispers.isEnabled()) {
			for (String phrase : WHISPER_KEYWORDS) {
				if (lower.contains(phrase)) {
					return "Whisper";
				}
			}
		}
		if (matchInvites.isEnabled()) {
			for (String phrase : INVITE_KEYWORDS) {
				if (lower.contains(phrase)) {
					return "Invite";
				}
			}
		}
		if (matchServerAlerts.isEnabled()) {
			for (String phrase : SERVER_KEYWORDS) {
				if (lower.contains(phrase)) {
					return "Alert";
				}
			}
		}
		if (matchDeathMessages.isEnabled()) {
			for (String phrase : DEATH_KEYWORDS) {
				if (lower.contains(phrase)) {
					return "Death";
				}
			}
		}
		if (matchTradeAuction.isEnabled()) {
			for (String phrase : TRADE_KEYWORDS) {
				if (lower.contains(phrase)) {
					return "Trade";
				}
			}
		}
		return null;
	}

	/** Checks whether a chat line was sent by the local player using sender metadata or common chat prefixes. */
	public static boolean isOwnMessage(String cleanMessage, @Nullable String playerName, @Nullable String senderName) {
		if (playerName == null || playerName.isBlank()) {
			return false;
		}
		if (senderName != null && senderName.equalsIgnoreCase(playerName)) {
			return true;
		}
		String trimmed = cleanMessage.trim();
		String pLower = playerName.toLowerCase(Locale.ROOT);
		String tLower = trimmed.toLowerCase(Locale.ROOT);
		// Vanilla format: <PlayerName> message
		if (tLower.startsWith("<" + pLower + ">")) {
			return true;
		}
		// Common server formats: [Rank] PlayerName: message, PlayerName » message, PlayerName > message
		int sep = firstSenderDelimiter(trimmed);
		if (sep > 0 && sep <= 48) {
			String prefix = tLower.substring(0, sep).trim();
			if (prefix.equals(pLower) || prefix.endsWith(" " + pLower) || prefix.endsWith("]" + pLower)) {
				return true;
			}
		}
		return false;
	}

	private static String stripOwnSenderPrefix(String cleanMessage, String playerName) {
		String trimmed = cleanMessage.trim();
		String pLower = playerName.toLowerCase(Locale.ROOT);
		String tLower = trimmed.toLowerCase(Locale.ROOT);
		String angleTag = "<" + pLower + ">";
		if (tLower.startsWith(angleTag)) {
			return trimmed.substring(angleTag.length()).trim();
		}
		int sep = firstSenderDelimiter(trimmed);
		if (sep > 0 && sep <= 48) {
			String prefix = tLower.substring(0, sep).trim();
			if (prefix.equals(pLower) || prefix.endsWith(" " + pLower) || prefix.endsWith("]" + pLower)) {
				return trimmed.substring(sep + 1).trim();
			}
		}
		return trimmed;
	}

	private static int firstSenderDelimiter(String text) {
		int best = -1;
		int limit = Math.min(text.length(), 48);
		for (int i = 0; i < limit; i++) {
			char c = text.charAt(i);
			if (c == ':' || c == '»' || c == '>') {
				// Avoid matching timestamps like [12:34]
				if (c == ':' && i > 0 && i + 1 < text.length()
						&& Character.isDigit(text.charAt(i - 1)) && Character.isDigit(text.charAt(i + 1))) {
					continue;
				}
				best = i;
				break;
			}
		}
		return best;
	}

	/** Case-insensitive token/word-boundary match (both args already lowercase). */
	public static boolean containsWord(String lowerHaystack, String lowerNeedle) {
		if (lowerNeedle.isEmpty() || lowerHaystack.isEmpty()) {
			return false;
		}
		int idx = 0;
		int nLen = lowerNeedle.length();
		while ((idx = lowerHaystack.indexOf(lowerNeedle, idx)) >= 0) {
			boolean leftOk = idx == 0 || !isWordChar(lowerHaystack.charAt(idx - 1));
			int after = idx + nLen;
			boolean rightOk = after >= lowerHaystack.length() || !isWordChar(lowerHaystack.charAt(after));
			if (leftOk && rightOk) {
				return true;
			}
			idx += 1;
		}
		return false;
	}

	private static boolean isWordChar(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	public static String stripFormatting(String raw) {
		return raw == null ? "" : FORMATTING_CODES.matcher(raw).replaceAll("");
	}

	private static @Nullable String resolveLocalPlayerName(@Nullable Minecraft mc) {
		if (mc == null) {
			return null;
		}
		if (mc.player != null) {
			return mc.player.getGameProfile().name();
		}
		return mc.getUser() != null ? mc.getUser().getName() : null;
	}

	@Override
	protected void onDisable() {
		resetCooldown();
	}
}
