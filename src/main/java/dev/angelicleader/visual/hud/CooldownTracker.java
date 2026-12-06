package dev.angelicleader.visual.hud;

import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Your item cooldowns (group, start, duration), fed by a mixin on ItemCooldowns#onCooldownStarted / Ended. */
public final class CooldownTracker {
	public record Entry(Identifier group, long startMs, long durationMs) {
		public long remainingMs(long now) {
			return Math.max(0, startMs + durationMs - now);
		}
	}

	private static final Map<Identifier, Entry> ACTIVE = new LinkedHashMap<>();

	private CooldownTracker() {
	}

	public static synchronized void started(Identifier group, int ticks) {
		ACTIVE.put(group, new Entry(group, System.currentTimeMillis(), ticks * 50L));
	}

	public static synchronized void ended(Identifier group) {
		ACTIVE.remove(group);
	}

	public static synchronized java.util.List<Entry> active() {
		long now = System.currentTimeMillis();
		ACTIVE.values().removeIf(e -> e.remainingMs(now) <= 0);
		return java.util.List.copyOf(ACTIVE.values());
	}

	public static synchronized void clear() {
		ACTIVE.clear();
	}
}
