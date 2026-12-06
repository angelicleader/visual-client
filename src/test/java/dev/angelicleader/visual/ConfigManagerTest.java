package dev.angelicleader.visual;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.angelicleader.visual.config.BootstrapPrefs;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerTest {
	static class Mod extends Module {
		final NumberSetting scale = add(new NumberSetting("Scale", 1, 0.5, 2, 0.05));
		final ModeSetting mode = add(new ModeSetting("Mode", "A", "A", "B"));
		final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFFFF));

		Mod(String name) {
			super(name, "", Category.HUD);
		}
	}

	private static ModuleManager fresh() {
		ModuleManager mm = new ModuleManager();
		mm.register(new Mod("Target HUD"));
		mm.register(new Mod("Potions"));
		mm.register(new ClientSettings());
		return mm;
	}

	@Test
	void saveLoadRoundTrip(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("sub/config.json");
		ModuleManager a = fresh();
		Mod t = (Mod) a.get("Target HUD");
		t.setEnabled(true);
		t.scale.set(1.5);
		t.mode.set("B");
		t.color.set(0xFF6C5CE7);
		t.getBind().set(229);
		new ConfigManager(a, file).save();
		assertTrue(Files.exists(file));
		assertFalse(Files.exists(dir.resolve("sub/config.json.tmp")));

		ModuleManager b = fresh();
		assertTrue(new ConfigManager(b, file).load());
		Mod t2 = (Mod) b.get("Target HUD");
		assertTrue(t2.isEnabled());
		assertEquals(1.5, t2.scale.get());
		assertEquals("B", t2.mode.get());
		assertEquals(0xFF6C5CE7, t2.color.argb());
		assertEquals(229, t2.getBind().key());
		assertFalse(b.get("Potions").isEnabled());
	}

	@Test
	void toleratesUnknownAndInvalidEntries() {
		ModuleManager mm = fresh();
		JsonObject root = JsonParser.parseString("""
				{"version":1,"modules":{
				  "Ghost":{"enabled":true},
				  "Potions":{"enabled":true,"settings":{"Scale":"big","Mode":"B","Nope":1}}
				}}""").getAsJsonObject();
		int errors = new ConfigManager(mm, Path.of("unused")).fromJson(root);
		assertEquals(3, errors, "unknown module, bad scale type, unknown setting");
		Mod p = (Mod) mm.get("Potions");
		assertTrue(p.isEnabled());
		assertEquals("B", p.mode.get());
		assertEquals(1.0, p.scale.get());
	}

	@Test
	void corruptFileKeepsDefaults(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("config.json");
		Files.writeString(file, "{not json");
		ModuleManager mm = fresh();
		assertFalse(new ConfigManager(mm, file).load());
		assertFalse(new ConfigManager(mm, dir.resolve("missing.json")).load());
	}

	@Test
	void clientSettingsCannotBeDisabled() {
		ClientSettings cs = new ClientSettings();
		cs.setEnabled(false);
		assertTrue(cs.isEnabled());
		assertFalse(cs.isVisibleInArrayList());
	}

	@Test
	void bootstrapVulkanSwitchAppliesOnce(@TempDir Path dir) {
		Path f = dir.resolve("bootstrap.json");
		BootstrapPrefs p = new BootstrapPrefs(f);
		assertTrue(p.shouldApplyVulkan());
		p.markVulkanApplied();
		assertFalse(new BootstrapPrefs(f).shouldApplyVulkan(), "never re-applied after a fallback");
		BootstrapPrefs q = new BootstrapPrefs(f);
		q.setPreferVulkan(false);
		assertFalse(new BootstrapPrefs(f).shouldApplyVulkan());
		q.setPreferVulkan(true);
		assertTrue(new BootstrapPrefs(f).shouldApplyVulkan(), "re-enabling arms the switch again");
	}
}
