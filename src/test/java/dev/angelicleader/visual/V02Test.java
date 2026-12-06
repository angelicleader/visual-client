package dev.angelicleader.visual;

import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.hud.ListCard;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** v0.2: English interface (module / tab names), compact HUD timers. */
class V02Test {
	static final class Named extends Module {
		Named(String name) {
			super(name, "test module", Category.VISUALS);
		}
	}

	@Test
	void interfaceIsEnglish() {
		Module m = new Named("Full Bright");
		assertEquals("Full Bright", Lang.name(m));
		assertEquals("Visuals", Lang.tab(Category.VISUALS));
		assertEquals("HUD", Lang.tab(Category.HUD));
		assertEquals("Utilities", Lang.tab(Category.UTILITIES));
		assertEquals("HUD Blur", Lang.t("HUD Blur"));
		assertEquals("Full Bright Settings", Lang.settingsTitle(m));
	}

	@Test
	void searchFindsModulesByName() {
		ModuleManager mm = new ModuleManager();
		Module m = mm.register(new Named("Full Bright"));
		mm.register(new Named("Zoom"));
		assertEquals(1, mm.search("bright").size());
		assertSame(m, mm.search("bright").getFirst());
	}

	@Test
	void compactTimerMatchesTheReference() {
		assertEquals("3s", ListCard.compactTime(60, false));
		assertEquals("1m4s", ListCard.compactTime(64 * 20, false));
		assertEquals("1s", ListCard.compactTime(1, false));
		assertEquals("0s", ListCard.compactTime(0, false));
		assertEquals("∞", ListCard.compactTime(5, true));
	}
}
