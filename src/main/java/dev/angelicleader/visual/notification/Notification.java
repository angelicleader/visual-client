package dev.angelicleader.visual.notification;

public record Notification(String title, String text, Type type, long createdMs, long durationMs) {
	public enum Type {
		INFO, SUCCESS, WARNING, ERROR
	}

	public long age(long nowMs) {
		return nowMs - createdMs;
	}

	public boolean isExpired(long nowMs) {
		return age(nowMs) >= durationMs;
	}

	/** 0..1 progress of the lifetime bar. */
	public float progress(long nowMs) {
		return durationMs <= 0 ? 1f : Math.max(0f, Math.min(1f, age(nowMs) / (float) durationMs));
	}
}
