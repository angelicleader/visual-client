package dev.angelicleader.visual.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A bounded number with a step. Values are clamped to [min, max] and snapped to the step grid. */
public class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private final String suffix;

	public NumberSetting(String name, double defaultValue, double min, double max, double step) {
		this(name, defaultValue, min, max, step, "");
	}

	public NumberSetting(String name, double defaultValue, double min, double max, double step, String suffix) {
		super(name, defaultValue);
		if (min > max) {
			throw new IllegalArgumentException("min > max for " + name);
		}
		if (step < 0) {
			throw new IllegalArgumentException("negative step for " + name);
		}
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
		this.value = sanitize(defaultValue);
	}

	@Override
	protected Double sanitize(Double raw) {
		double v = raw.isNaN() ? min : raw;
		v = Math.max(min, Math.min(max, v));
		if (step > 0) {
			v = min + Math.round((v - min) / step) * step;
			v = Math.max(min, Math.min(max, v));
			// trim floating point noise such as 0.30000000000000004
			v = Math.round(v * 1e6) / 1e6;
		}
		return v;
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public double getStep() {
		return step;
	}

	public String getSuffix() {
		return suffix;
	}

	public float floatValue() {
		return value.floatValue();
	}

	public int intValue() {
		return (int) Math.round(value);
	}

	/** Position of the value on the slider, 0..1. */
	public double getProgress() {
		return max == min ? 0 : (value - min) / (max - min);
	}

	public void setProgress(double progress) {
		set(min + Math.max(0, Math.min(1, progress)) * (max - min));
	}

	public String format() {
		String s;
		if (step >= 1 && Math.abs(value - Math.rint(value)) < 1e-9) {
			s = Long.toString(Math.round(value));
		} else {
			s = String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
		}
		return s + suffix;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public boolean fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsDouble());
			return true;
		}
		return false;
	}
}
