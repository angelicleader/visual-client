package dev.angelicleader.visual.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A GLFW key code. {@link #NONE} (-1) means unbound. */
public class BindSetting extends Setting<Integer> {
	public static final int NONE = -1;

	public BindSetting(String name, int defaultKey) {
		super(name, defaultKey);
	}

	public int key() {
		return value;
	}

	public boolean isBound() {
		return value != NONE;
	}

	public boolean matches(int keyCode) {
		return isBound() && keyCode == value;
	}

	@Override
	protected Integer sanitize(Integer raw) {
		return raw < NONE ? NONE : raw;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public boolean fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsInt());
			return true;
		}
		return false;
	}
}
