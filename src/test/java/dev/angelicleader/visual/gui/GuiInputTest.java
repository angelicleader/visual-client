package dev.angelicleader.visual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.VisualModules;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.modules.client.NameProtect;
import dev.angelicleader.visual.modules.hud.ArmorHud;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.CooldownsHud;
import dev.angelicleader.visual.modules.hud.Coordinates;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.modules.hud.NotificationsHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.hud.Watermark;
import dev.angelicleader.visual.modules.visuals.Crosshair;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies MC 26.3 SDL3 mouse button constants, drag clamping, and clean ON/OFF toggling across all modules. */
class GuiInputTest {

	@Test
	void sdl3MouseButtonConstantsMatchClickGuiHelpers() {
		// MC 26.3 uses SDL3 button codes (LEFT=1, MIDDLE=2, RIGHT=3), NOT legacy GLFW codes (0, 1, 2).
		assertEquals(1, InputConstants.MOUSE_BUTTON_LEFT);
		assertEquals(2, InputConstants.MOUSE_BUTTON_MIDDLE);
		assertEquals(3, InputConstants.MOUSE_BUTTON_RIGHT);

		assertTrue(ClickGuiScreen.isLeftClick(InputConstants.MOUSE_BUTTON_LEFT));
		assertFalse(ClickGuiScreen.isLeftClick(0), "Legacy GLFW button 0 must not be treated as left click");
		assertFalse(ClickGuiScreen.isLeftClick(InputConstants.MOUSE_BUTTON_RIGHT));

		assertTrue(ClickGuiScreen.isRightClick(InputConstants.MOUSE_BUTTON_RIGHT));
		assertFalse(ClickGuiScreen.isRightClick(InputConstants.MOUSE_BUTTON_LEFT),
				"SDL3 left click (1) must never be misclassified as right click");
		assertFalse(ClickGuiScreen.isRightClick(0));
	}

	@Test
	void windowAndPopupDragClampingKeepsControlsReachable() {
		// ClickGUI window clamping keeps at least 80 layout px horizontally and 60 vertically inside viewport
		assertEquals(-ClickGuiScreen.W + 80f, ClickGuiScreen.clampWindowX(-5000f, 1600f), 1e-3f);
		assertEquals(1520f, ClickGuiScreen.clampWindowX(5000f, 1600f), 1e-3f);
		assertEquals(320f, ClickGuiScreen.clampWindowX(320f, 1600f), 1e-3f);

		assertEquals(0f, ClickGuiScreen.clampWindowY(-200f, 900f), 1e-3f);
		assertEquals(840f, ClickGuiScreen.clampWindowY(2000f, 900f), 1e-3f);
		assertEquals(150f, ClickGuiScreen.clampWindowY(150f, 900f), 1e-3f);

		// SettingsPanel popup clamping keeps the whole popup inside the viewport with a 4 px margin
		assertEquals(4f, SettingsPanel.clampPopupCoord(-100f, 240f, 1600f), 1e-3f);
		assertEquals(1356f, SettingsPanel.clampPopupCoord(2000f, 240f, 1600f), 1e-3f);
		assertEquals(420f, SettingsPanel.clampPopupCoord(420f, 240f, 1600f), 1e-3f);
		// Graceful behavior when viewport is smaller than popup
		assertEquals(4f, SettingsPanel.clampPopupCoord(50f, 500f, 400f), 1e-3f);
	}

	@Test
	void all71ToggleableModulesToggleOnAndOffCleanly() {
		ModuleManager modules = new ModuleManager();
		modules.register(new ClientSettings());
		modules.register(new NameProtect());
		modules.register(new Crosshair());
		modules.register(new Watermark());
		modules.register(new TargetHud());
		modules.register(new PotionHud());
		modules.register(new Hotkeys());
		modules.register(new ArrayListHud());
		modules.register(new NotificationsHud());
		modules.register(new Coordinates());
		modules.register(new FpsHud());
		modules.register(new ArmorHud());
		modules.register(new KeystrokesHud());
		modules.register(new CooldownsHud());
		VisualModules.registerAll(modules);

		assertEquals(72, modules.getModules().size());
		int toggledCount = 0;
		for (Module m : modules.getModules()) {
			if (m instanceof ClientSettings) {
				assertTrue(m.isEnabled());
				continue;
			}
			toggledCount++;
			boolean initial = m.isEnabled();
			assertDoesNotThrow(m::toggle, "First toggle threw for " + m.getName());
			assertEquals(!initial, m.isEnabled(), "First toggle did not flip " + m.getName());
			assertDoesNotThrow(m::toggle, "Second toggle threw for " + m.getName());
			assertEquals(initial, m.isEnabled(), "Second toggle did not restore " + m.getName());
		}
		assertEquals(71, toggledCount);
	}
}
