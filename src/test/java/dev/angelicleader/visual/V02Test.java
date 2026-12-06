package dev.angelicleader.visual;

import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.hud.ListCard;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** v0.2: one interface language (module / tab names), compact HUD timers. */
class V02Test {
	static final class Named extends Module {
		Named(String name, String ru) {
			super(name, "test module", Category.VISUALS);
			setNameRu(ru);
		}
	}

	@Test
	void russianIsTheDefaultLanguageForNamesAndTabs() {
		Module m = new Named("Fullbright", "Яркость");
		// without a running client the language defaults to Russian
		assertEquals("Яркость", Lang.name(m));
		assertEquals("Визуалы", Lang.tab(Category.VISUALS));
		assertEquals("Утилиты", Lang.tab(Category.UTILITIES));
		assertEquals("Размытие элементов", Lang.t("HUD Blur"));
		assertEquals("Настройки: Яркость", Lang.settingsTitle(m));
	}

	@Test
	void modulesWithoutRussianNameKeepTheirName() {
		Module m = new Named("FPS", null);
		assertEquals("FPS", Lang.name(m));
	}

	@Test
	void searchFindsModulesByRussianName() {
		ModuleManager mm = new ModuleManager();
		Module m = mm.register(new Named("Fullbright", "Яркость"));
		mm.register(new Named("Zoom", "Зум"));
		assertEquals(1, mm.search("ярк").size());
		assertSame(m, mm.search("ярк").getFirst());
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
