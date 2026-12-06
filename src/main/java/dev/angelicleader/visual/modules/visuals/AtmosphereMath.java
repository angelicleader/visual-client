package dev.angelicleader.visual.modules.visuals;

/** Pure time mapping of the Atmosphere module (unit-tested). */
public final class AtmosphereMath {
	public static final long DAY = 24000L;

	private AtmosphereMath() {
	}

	/** Keeps the real day number (moon phase) and replaces the time of day with {@code timeOfDay}. */
	public static long fixedTime(long realTicks, long timeOfDay) {
		long day = Math.floorDiv(realTicks, DAY);
		return day * DAY + Math.floorMod(timeOfDay, DAY);
	}

	/** Time of day that starts at {@code start} and advances {@code speed} times faster than normal. */
	public static long cycleTime(long realTicks, long start, long elapsedTicks, double speed) {
		return fixedTime(realTicks, start + (long) Math.floor(elapsedTicks * speed));
	}
}
