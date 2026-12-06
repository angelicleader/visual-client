package dev.angelicleader.visual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.setting.Setting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Saves and loads module state as JSON:
 * <pre>{ "version": 1, "modules": { "Target HUD": { "enabled": true, "bind": -1, "settings": { "Scale": 1.0 } } } }</pre>
 * Unknown modules/settings in the file are ignored, missing ones keep defaults, so configs survive updates.
 */
public class ConfigManager {
	public static final int VERSION = 1;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final ModuleManager modules;
	private final Path file;

	public ConfigManager(ModuleManager modules, Path file) {
		this.modules = modules;
		this.file = file;
	}

	public Path getFile() {
		return file;
	}

	public JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("version", VERSION);
		JsonObject mods = new JsonObject();
		for (Module m : modules.getModules()) {
			JsonObject obj = new JsonObject();
			obj.addProperty("enabled", m.isEnabled());
			obj.add("bind", m.getBind().toJson());
			JsonObject settings = new JsonObject();
			for (Setting<?> s : m.getSettings()) {
				settings.add(s.getName(), s.toJson());
			}
			obj.add("settings", settings);
			mods.add(m.getName(), obj);
		}
		root.add("modules", mods);
		return root;
	}

	/** Applies a config object. Returns the number of values that could not be applied. */
	public int fromJson(JsonObject root) {
		int errors = 0;
		if (root == null || !root.has("modules") || !root.get("modules").isJsonObject()) {
			return 1;
		}
		JsonObject mods = root.getAsJsonObject("modules");
		for (String name : mods.keySet()) {
			Module m = modules.get(name);
			JsonElement el = mods.get(name);
			if (m == null || !el.isJsonObject()) {
				errors++;
				continue;
			}
			JsonObject obj = el.getAsJsonObject();
			if (obj.has("settings") && obj.get("settings").isJsonObject()) {
				JsonObject settings = obj.getAsJsonObject("settings");
				for (String sName : settings.keySet()) {
					Setting<?> s = m.getSetting(sName);
					if (s == null || !s.fromJson(settings.get(sName))) {
						errors++;
					}
				}
			}
			if (obj.has("bind") && !m.getBind().fromJson(obj.get("bind"))) {
				errors++;
			}
			if (obj.has("enabled") && obj.get("enabled").isJsonPrimitive()) {
				m.setEnabled(obj.get("enabled").getAsBoolean());
			}
		}
		return errors;
	}

	public void save() throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, GSON.toJson(toJson()), StandardCharsets.UTF_8);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Loads the file if present. Returns false when there was no file or it was unreadable (defaults stay). */
	public boolean load() {
		if (!Files.isRegularFile(file)) {
			return false;
		}
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!parsed.isJsonObject()) {
				return false;
			}
			fromJson(parsed.getAsJsonObject());
			return true;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}
}
