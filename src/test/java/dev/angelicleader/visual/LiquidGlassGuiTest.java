package dev.angelicleader.visual;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.config.ConfigManager;
import dev.angelicleader.visual.gui.LiquidGlassScreen;
import dev.angelicleader.visual.gui.LiquidGlassSheet;
import dev.angelicleader.visual.gui.UltraChatTrigger;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.modules.client.ClientSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pure unit tests for LiquidGlassScreen / LiquidGlassSheet math, filtering, clamping, and Ultra213 state roundtrip. */
class LiquidGlassGuiTest {
	static final class StubModule extends Module {
		StubModule(String name, String desc, Category cat, boolean enabled) {
			super(name, desc, cat);
			setEnabled(enabled);
		}
	}

	@BeforeEach
	@AfterEach
	void clearPendingFlag() {
		UltraChatTrigger.consumePendingOpen();
	}

	@Test
	void sdl3MouseButtonHelpersRejectLegacyGlfwCodes() {
		assertEquals(1, InputConstants.MOUSE_BUTTON_LEFT);
		assertEquals(3, InputConstants.MOUSE_BUTTON_RIGHT);

		assertTrue(LiquidGlassScreen.isLeftClick(InputConstants.MOUSE_BUTTON_LEFT));
		assertFalse(LiquidGlassScreen.isLeftClick(0));
		assertFalse(LiquidGlassScreen.isLeftClick(InputConstants.MOUSE_BUTTON_RIGHT));

		assertTrue(LiquidGlassScreen.isRightClick(InputConstants.MOUSE_BUTTON_RIGHT));
		assertFalse(LiquidGlassScreen.isRightClick(InputConstants.MOUSE_BUTTON_LEFT));
		assertFalse(LiquidGlassScreen.isRightClick(0));
	}

	@Test
	void responsiveScaleFitsAcrossResolutionsAndUiScales() {
		// 1920x1080 at Auto guiScale=4 -> guiScaled 480x270, uiPx=0.25, uiScale=1.2 => base=0.25, fits 1:1
		float s1080 = LiquidGlassScreen.computeScale(480, 270, 0.25f, 1.2f);
		assertEquals(0.25f, s1080, 1e-4f);
		assertTrue(LiquidGlassScreen.W * s1080 <= 480f);
		assertTrue(LiquidGlassScreen.H * s1080 <= 270f);

		// 1280x720 at guiScale=3 -> guiScaled 427x240, uiPx=1/3, uiScale=1.2 => shrinks smoothly to fit
		float s720 = LiquidGlassScreen.computeScale(427, 240, 1f / 3f, 1.2f);
		assertTrue(LiquidGlassScreen.W * s720 <= 427f);
		assertTrue(LiquidGlassScreen.H * s720 <= 240f);
		assertTrue(s720 > 0.1f);

		// 2560x1440 at guiScale=4 -> guiScaled 640x360, uiPx=0.25, uiScale=1.6 => fits cleanly
		float s1440 = LiquidGlassScreen.computeScale(640, 360, 0.25f, 1.6f);
		assertTrue(LiquidGlassScreen.W * s1440 <= 640f);
		assertTrue(LiquidGlassScreen.H * s1440 <= 360f);
	}

	@Test
	void windowAndSheetDragClampingAndDefaultPlacement() {
		// Main window clamping keeps at least 100 layout px horizontally and 64 vertically inside viewport
		assertEquals(-LiquidGlassScreen.W + 100f, LiquidGlassScreen.clampWindowX(-4000f, 1920f), 1e-3f);
		assertEquals(1820f, LiquidGlassScreen.clampWindowX(4000f, 1920f), 1e-3f);
		assertEquals(510f, LiquidGlassScreen.clampWindowX(510f, 1920f), 1e-3f);

		assertEquals(8f, LiquidGlassScreen.clampWindowY(-100f, 1080f), 1e-3f);
		assertEquals(1016f, LiquidGlassScreen.clampWindowY(2000f, 1080f), 1e-3f);
		assertEquals(260f, LiquidGlassScreen.clampWindowY(260f, 1080f), 1e-3f);

		// Sheet clamping keeps the full sheet within MARGIN=10 of viewport bounds
		assertEquals(LiquidGlassSheet.MARGIN, LiquidGlassSheet.clampCoord(-50f, 276f, 1920f), 1e-3f);
		assertEquals(1920f - 276f - LiquidGlassSheet.MARGIN, LiquidGlassSheet.clampCoord(3000f, 276f, 1920f), 1e-3f);
		assertEquals(LiquidGlassSheet.MARGIN, LiquidGlassSheet.clampCoord(50f, 500f, 400f), 1e-3f);

		// Default sheet placement: right of window when room exists
		float[] rightOrigin = LiquidGlassSheet.computeDefaultOrigin(510f, 260f, 900f, 276f, 400f, 1920f, 1080f);
		assertEquals(510f + 900f + LiquidGlassSheet.GAP_FROM_WINDOW, rightOrigin[0], 1e-3f);
		assertEquals(260f, rightOrigin[1], 1e-3f);

		// Falls back to left of window when right side is tight
		float[] leftOrigin = LiquidGlassSheet.computeDefaultOrigin(900f, 260f, 900f, 276f, 400f, 1920f, 1080f);
		assertEquals(900f - 276f - LiquidGlassSheet.GAP_FROM_WINDOW, leftOrigin[0], 1e-3f);

		// Falls back gracefully inside viewport when neither side has room
		float[] tightOrigin = LiquidGlassSheet.computeDefaultOrigin(20f, 20f, 900f, 276f, 400f, 960f, 600f);
		assertTrue(tightOrigin[0] >= LiquidGlassSheet.MARGIN && tightOrigin[0] + 276f <= 960f - LiquidGlassSheet.MARGIN + 1e-3f);
	}

	@Test
	void tabFilteringCrossCategorySearchAndActiveCountExcludeClientSettings() {
		ModuleManager mm = new ModuleManager();
		mm.register(new ClientSettings());
		Module zVisual = mm.register(new StubModule("Zoom", "Camera zoom", Category.VISUALS, true));
		Module aVisual = mm.register(new StubModule("Atmosphere", "Sky time", Category.VISUALS, false));
		Module hudMod = mm.register(new StubModule("Target HUD", "Shows target", Category.HUD, true));
		Module utilMod = mm.register(new StubModule("Toggle Sprint", "Auto sprint", Category.UTILITIES, true));

		List<Module> visuals = LiquidGlassScreen.filterModules(mm.getModules(), Category.VISUALS, "");
		assertEquals(List.of(aVisual, zVisual), visuals, "Visuals tab must sort alphabetically and exclude other tabs");

		List<Module> utilities = LiquidGlassScreen.filterModules(mm.getModules(), Category.UTILITIES, "   ");
		assertEquals(List.of(utilMod), utilities, "Utilities tab must exclude ClientSettings");

		// Search spans across all categories regardless of active tab
		List<Module> searched = LiquidGlassScreen.filterModules(mm.getModules(), Category.VISUALS, "target");
		assertEquals(List.of(hudMod), searched);

		// Active count ignores ClientSettings (always enabled)
		assertEquals(3, LiquidGlassScreen.countActiveModules(mm.getModules()));
	}

	@Test
	void ultra213TriggerRoundTripsLiquidGlassSettingInConfig(@TempDir Path dir) throws Exception {
		Path cfgFile = dir.resolve("config.json");
		ModuleManager mm = new ModuleManager();
		ClientSettings cs = mm.register(new ClientSettings());
		assertFalse(cs.liquidGlassGui.isEnabled(), "Liquid Glass GUI must default to Classic (false)");

		Runnable onToggle = () -> {
			cs.liquidGlassGui.toggle();
			UltraChatTrigger.requestOpen();
		};

		// First trigger: cancels outgoing chat, enables Liquid Glass, requests deferred open
		assertFalse(UltraChatTrigger.handleOutgoingChat("Ultra213", onToggle, Runnable::run));
		assertTrue(cs.liquidGlassGui.isEnabled());
		assertTrue(UltraChatTrigger.consumePendingOpen());
		assertFalse(UltraChatTrigger.consumePendingOpen());

		// ConfigManager persists Liquid Glass mode cleanly
		new ConfigManager(mm, cfgFile).save();
		ModuleManager reloaded = new ModuleManager();
		ClientSettings csReloaded = reloaded.register(new ClientSettings());
		assertTrue(new ConfigManager(reloaded, cfgFile).load());
		assertTrue(csReloaded.liquidGlassGui.isEnabled());

		// Second trigger (case-insensitive with padding): toggles back to Classic GUI
		assertFalse(UltraChatTrigger.handleOutgoingChat("  ultra213 ", () -> {
			csReloaded.liquidGlassGui.toggle();
			UltraChatTrigger.requestOpen();
		}, Runnable::run));
		assertFalse(csReloaded.liquidGlassGui.isEnabled());
		assertTrue(UltraChatTrigger.consumePendingOpen());

		// Non-matching chat message never toggles
		assertTrue(UltraChatTrigger.handleOutgoingChat("hello Ultra213", onToggle, Runnable::run));
		assertFalse(csReloaded.liquidGlassGui.isEnabled());
	}

	@Test
	void presetColorCycleWrapsCleanly() {
		int start = LiquidGlassSheet.nextPresetColor(0xFF123456);
		int cur = start;
		for (int i = 0; i < 10; i++) {
			cur = LiquidGlassSheet.nextPresetColor(cur);
		}
		assertEquals(start, cur, "Color preset cycle should wrap cleanly after a full pass");
	}
}
