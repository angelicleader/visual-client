package dev.angelicleader.visual.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.LongSupplier;

/** Keeps the live notifications; the HUD element draws them. Old ones are dropped past {@link #MAX}. */
public class NotificationManager {
	public static final int MAX = 3;
	/** How long a notification stays after expiring, for its exit animation. */
	public static final long EXIT_MS = 140;

	private final List<Notification> list = new ArrayList<>();
	private final LongSupplier clock;

	public NotificationManager() {
		this(() -> System.nanoTime() / 1_000_000L);
	}

	public NotificationManager(LongSupplier clock) {
		this.clock = clock;
	}

	public long now() {
		return clock.getAsLong();
	}

	public Notification push(String title, String text, Notification.Type type, long durationMs) {
		Notification n = new Notification(title, text, type, now(), durationMs);
		list.add(n);
		while (list.size() > MAX) {
			list.removeFirst();
		}
		return n;
	}

	public void tick() {
		long now = now();
		list.removeIf(n -> n.age(now) >= n.durationMs() + EXIT_MS);
	}

	public List<Notification> getActive() {
		return Collections.unmodifiableList(list);
	}

	public void clear() {
		list.clear();
	}
}
