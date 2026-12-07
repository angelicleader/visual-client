package dev.angelicleader.visual.gui;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-side chat trigger for {@link #TRIGGER}. Intercepts outgoing chat via Fabric's
 * {@link ClientSendMessageEvents#ALLOW_CHAT} before {@code ClientPacketListener.sendChat}
 * transmits a packet, schedules the toggle callback on the Minecraft client thread, and
 * exposes a one-shot deferred-open flag so the ClickGUI opens cleanly after
 * {@code ChatScreen} finishes calling {@code mc.gui.setScreen(null)}.
 */
public final class UltraChatTrigger {
	public static final String TRIGGER = "Ultra213";

	private static final AtomicBoolean PENDING_OPEN = new AtomicBoolean(false);

	private UltraChatTrigger() {
	}

	/**
	 * Returns {@code true} iff the outgoing chat text matches {@link #TRIGGER}
	 * (case-insensitive, surrounding whitespace ignored). Substrings and slash commands
	 * never match.
	 */
	public static boolean matches(String message) {
		return message != null && message.trim().equalsIgnoreCase(TRIGGER);
	}

	/**
	 * Registers the {@link ClientSendMessageEvents#ALLOW_CHAT} listener. When an outgoing
	 * chat message matches {@link #TRIGGER}, schedules {@code onToggle} on the Minecraft
	 * client thread via {@link Minecraft#execute(Runnable)} and cancels sending by
	 * returning {@code false}.
	 */
	public static void register(Runnable onToggle) {
		Objects.requireNonNull(onToggle, "onToggle");
		ClientSendMessageEvents.ALLOW_CHAT.register(message ->
				handleOutgoingChat(message, onToggle, Minecraft.getInstance()));
	}

	/**
	 * Core {@link ClientSendMessageEvents.AllowChat} handler separated for unit testing.
	 * Returns {@code false} (cancel send) and dispatches {@code onToggle} when
	 * {@link #matches(String)} is {@code true}; otherwise returns {@code true}.
	 */
	public static boolean handleOutgoingChat(String message, Runnable onToggle, Executor clientExecutor) {
		Objects.requireNonNull(onToggle, "onToggle");
		if (!matches(message)) {
			return true;
		}
		if (clientExecutor != null) {
			clientExecutor.execute(onToggle);
		} else {
			onToggle.run();
		}
		return false;
	}

	/** Marks the ClickGUI to open on the next client tick once {@code ChatScreen} has closed. */
	public static void requestOpen() {
		PENDING_OPEN.set(true);
	}

	/**
	 * Atomically consumes the deferred-open flag. Returns {@code true} once after
	 * {@link #requestOpen()} and {@code false} on subsequent calls until requested again.
	 */
	public static boolean consumePendingOpen() {
		return PENDING_OPEN.getAndSet(false);
	}
}
