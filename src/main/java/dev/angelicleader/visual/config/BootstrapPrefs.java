package dev.angelicleader.visual.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tiny file read before the game picks its graphics backend. Records that the one-time "prefer Vulkan" switch has
 * been applied, so a vanilla crash-fallback to Default/OpenGL is respected afterwards and never loops.
 */
public final class BootstrapPrefs {
	private final Path file;
	private boolean vulkanApplied;
	private boolean preferVulkan = true;

	public BootstrapPrefs(Path file) {
		this.file = file;
		load();
	}

	private void load() {
		try {
			if (Files.isRegularFile(file)) {
				JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
				vulkanApplied = o.has("vulkanApplied") && o.get("vulkanApplied").getAsBoolean();
				preferVulkan = !o.has("preferVulkan") || o.get("preferVulkan").getAsBoolean();
			}
		} catch (IOException | RuntimeException ignored) {
			// defaults
		}
	}

	public void save() {
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			JsonObject o = new JsonObject();
			o.addProperty("vulkanApplied", vulkanApplied);
			o.addProperty("preferVulkan", preferVulkan);
			Files.writeString(file, o.toString(), StandardCharsets.UTF_8);
		} catch (IOException ignored) {
			// not critical
		}
	}

	/** True exactly when the switch should be applied now (preferred, not yet applied). */
	public boolean shouldApplyVulkan() {
		return preferVulkan && !vulkanApplied;
	}

	public void markVulkanApplied() {
		vulkanApplied = true;
		save();
	}

	public void setPreferVulkan(boolean prefer) {
		if (prefer != preferVulkan) {
			preferVulkan = prefer;
			if (prefer) {
				vulkanApplied = false;
			}
			save();
		}
	}

	public boolean isVulkanApplied() {
		return vulkanApplied;
	}
}
