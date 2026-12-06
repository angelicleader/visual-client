package dev.angelicleader.visual;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.module.ModuleManager;
import dev.angelicleader.visual.setting.BoolSetting;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModuleManagerTest {
	static class Dummy extends Module {
		int enables;
		int disables;
		final BoolSetting flag = add(new BoolSetting("Flag", false));

		Dummy(String name, Category c, int key) {
			super(name, "dummy " + name, c, key);
		}

		@Override
		protected void onEnable() {
			enables++;
		}

		@Override
		protected void onDisable() {
			disables++;
		}
	}

	@Test
	void registerToggleAndListeners() {
		ModuleManager mm = new ModuleManager();
		Dummy a = mm.register(new Dummy("Alpha", Category.HUD, 10));
		List<String> events = new ArrayList<>();
		mm.addToggleListener((m, on) -> events.add(m.getName() + ":" + on));
		a.toggle();
		a.setEnabled(true); // no-op
		a.toggle();
		assertEquals(1, a.enables);
		assertEquals(1, a.disables);
		assertEquals(List.of("Alpha:true", "Alpha:false"), events);
	}

	@Test
	void duplicateNamesRejected() {
		ModuleManager mm = new ModuleManager();
		mm.register(new Dummy("Alpha", Category.HUD, -1));
		assertThrows(IllegalArgumentException.class, () -> mm.register(new Dummy("alpha", Category.VISUALS, -1)));
	}

	@Test
	void categorySortedAndSearch() {
		ModuleManager mm = new ModuleManager();
		mm.register(new Dummy("Zeta", Category.HUD, -1));
		mm.register(new Dummy("beta", Category.HUD, -1));
		mm.register(new Dummy("Crosshair", Category.VISUALS, -1));
		assertEquals(List.of("beta", "Zeta"), mm.byCategory(Category.HUD).stream().map(Module::getName).toList());
		assertEquals(List.of("Crosshair"), mm.search("cross").stream().map(Module::getName).toList());
		assertEquals(3, mm.search("").size());
		assertEquals(3, mm.search("dummy").size(), "search also matches descriptions");
	}

	@Test
	void keyPressTogglesBoundModulesOnly() {
		ModuleManager mm = new ModuleManager();
		Dummy a = mm.register(new Dummy("A", Category.HUD, 5));
		Dummy b = mm.register(new Dummy("B", Category.HUD, -1));
		assertEquals(1, mm.onKeyPressed(5));
		assertTrue(a.isEnabled());
		assertFalse(b.isEnabled());
		assertEquals(0, mm.onKeyPressed(-1), "unbound key never matches");
	}

	@Test
	void lookupByClassAndName() {
		ModuleManager mm = new ModuleManager();
		Dummy a = mm.register(new Dummy("A", Category.HUD, -1));
		assertSame(a, mm.get(Dummy.class));
		assertSame(a, mm.get("a"));
		assertNull(mm.get("missing"));
	}

	@Test
	void duplicateSettingRejected() {
		assertThrows(IllegalArgumentException.class, () -> new Module("X", "x", Category.HUD) {
			{
				add(new BoolSetting("Same", true));
				add(new BoolSetting("same", true));
			}
		});
	}
}
