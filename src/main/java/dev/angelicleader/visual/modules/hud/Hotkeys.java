package dev.angelicleader.visual.modules.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.hud.ListCard;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Enabled modules that have a key bind, with a keycap; sits under the Potions card until moved; hidden when empty. */
public class Hotkeys extends HudModule {
	private static final float DEFAULT_X = 1621 / 1920f;
	private static final float DEFAULT_Y = 300 / 1080f;

	public Hotkeys() {
		super("Hotkeys", "Enabled modules with a key bind", DEFAULT_X, DEFAULT_Y);
		setDescriptionRu("Включённые модули с клавишами");
		setNameRu("Горячие клавиши");
		setEnabled(true);
	}

	public static String keyName(int key) {
		if (key < 0) {
			return Lang.t("None");
		}
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
	}

	/** Every module with a key, enabled ones bright, disabled ones dimmed (official screenshot "Keybinds"). */
	private static List<Module> bound() {
		List<Module> out = new ArrayList<>();
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m.getBind().isBound()) {
				out.add(m);
			}
		}
		return out;
	}

	@Override
	public boolean shouldDraw() {
		return !bound().isEmpty();
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		List<ListCard.Row> rows = new ArrayList<>();
		for (Module m : bound()) {
			rows.add(new ListCard.Row(0, null, Lang.name(m), keyName(m.getBind().key()), !m.isEnabled()));
		}
		if (rows.isEmpty() && preview) {
			rows.add(new ListCard.Row(0, null, "HUD", "V", false));
			rows.add(new ListCard.Row(0, null, Lang.russian() ? "Прицел" : "Crosshair", "X", true));
		}
		String title = Lang.t("Hotkeys");
		width = ListCard.width(title, rows, 116);
		height = ListCard.height(rows);
		ListCard.draw(g, width, height, (gg, p) -> Icons.command(gg, p[0], p[1], Theme.accent2()), title, rows);
	}
}
