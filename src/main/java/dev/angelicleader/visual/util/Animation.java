package dev.angelicleader.visual.util;

import java.util.function.LongSupplier;

/**
 * Time-based animation from the current value to a target with an easing curve. Retargeting mid-way starts a new
 * segment from wherever the value currently is, so there is never a jump. The clock is injectable for tests.
 */
public class Animation {
	private final LongSupplier clockMs;
	private final Easing easing;
	private long durationMs;
	private double from;
	private double to;
	private long startMs;

	public Animation(double initial, long durationMs, Easing easing) {
		this(initial, durationMs, easing, () -> System.nanoTime() / 1_000_000L);
	}

	public Animation(double initial, long durationMs, Easing easing, LongSupplier clockMs) {
		this.clockMs = clockMs;
		this.easing = easing;
		this.durationMs = Math.max(0, durationMs);
		this.from = initial;
		this.to = initial;
		this.startMs = clockMs.getAsLong();
	}

	public double get() {
		if (durationMs == 0) {
			return to;
		}
		double t = (clockMs.getAsLong() - startMs) / (double) durationMs;
		if (t >= 1) {
			return to;
		}
		return from + (to - from) * easing.apply(t);
	}

	public float getFloat() {
		return (float) get();
	}

	public void animateTo(double target) {
		if (target == to) {
			return;
		}
		from = get();
		to = target;
		startMs = clockMs.getAsLong();
	}

	public void setDuration(long durationMs) {
		this.durationMs = Math.max(0, durationMs);
	}

	public void snapTo(double value) {
		from = value;
		to = value;
		startMs = clockMs.getAsLong();
	}

	public double getTarget() {
		return to;
	}

	public boolean isDone() {
		return durationMs == 0 || clockMs.getAsLong() - startMs >= durationMs;
	}
}
