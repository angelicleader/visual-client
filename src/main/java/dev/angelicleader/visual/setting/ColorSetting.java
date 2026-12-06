package dev.angelicleader.visual.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

/** ARGB colour, stored in JSON as "#AARRGGBB". */
public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, int defaultArgb) {
		super(name, defaultArgb);
	}

	public int argb() {
		return value;
	}

	public int alpha() {
		return value >>> 24;
	}

	public static String toHex(int argb) {
		return String.format(Locale.ROOT, "#%08X", argb);
	}

	/** Parses #RGB, #RRGGBB or #AARRGGBB (with or without '#'). Returns null when invalid. */
	public static Integer parseHex(String text) {
		if (text == null) {
			return null;
		}
		String s = text.trim();
		if (s.startsWith("#")) {
			s = s.substring(1);
		}
		if (!s.matches("[0-9a-fA-F]+")) {
			return null;
		}
		return switch (s.length()) {
			case 3 -> {
				int r = Integer.parseInt(s.substring(0, 1), 16) * 17;
				int g = Integer.parseInt(s.substring(1, 2), 16) * 17;
				int b = Integer.parseInt(s.substring(2, 3), 16) * 17;
				yield 0xFF000000 | r << 16 | g << 8 | b;
			}
			case 6 -> 0xFF000000 | Integer.parseInt(s, 16);
			case 8 -> (int) Long.parseLong(s, 16);
			default -> null;
		};
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(toHex(value));
	}

	@Override
	public boolean fromJson(JsonElement element) {
		if (element == null || !element.isJsonPrimitive()) {
			return false;
		}
		JsonPrimitive p = element.getAsJsonPrimitive();
		if (p.isNumber()) {
			set(p.getAsInt());
			return true;
		}
		Integer parsed = parseHex(p.getAsString());
		if (parsed == null) {
			return false;
		}
		set(parsed);
		return true;
	}
}
