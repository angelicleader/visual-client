package dev.angelicleader.visual.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

/** One value out of a fixed list of modes. */
public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String name, String defaultValue, String... modes) {
		super(name, defaultValue);
		if (modes.length == 0) {
			throw new IllegalArgumentException("ModeSetting needs at least one mode: " + name);
		}
		this.modes = List.of(modes);
		if (!this.modes.contains(defaultValue)) {
			throw new IllegalArgumentException("Default '" + defaultValue + "' is not a mode of " + name);
		}
	}

	public List<String> getModes() {
		return modes;
	}

	public boolean is(String mode) {
		return value.equalsIgnoreCase(mode);
	}

	public int index() {
		return modes.indexOf(value);
	}

	@Override
	protected String sanitize(String raw) {
		for (String mode : modes) {
			if (mode.equalsIgnoreCase(raw)) {
				return mode;
			}
		}
		return value;
	}

	public void cycle(boolean forward) {
		int i = index();
		int n = modes.size();
		set(modes.get(((forward ? i + 1 : i - 1) % n + n) % n));
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public boolean fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			String before = value;
			set(element.getAsString());
			return modes.stream().anyMatch(m -> m.equalsIgnoreCase(element.getAsString())) || before.equals(value);
		}
		return false;
	}
}
