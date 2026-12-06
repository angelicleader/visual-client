package dev.angelicleader.visual.modules.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Enabled modules that have a key bind, with a keycap; sits under the Potions card until moved; hidden when empty. */
public class Hotkeys extends HudModule {
	private static final float DEFAULT_X = 16 / 1920f;
	private static final float DEFAULT_Y = 300 / 1080f;

	public Hotkeys() {
		super("Hotkeys", "Enabled modules with a key bind", DEFAULT_X, DEFAULT_Y);
		setDescriptionRu("Включённые модули с клавишами");
		setEnabled(true);
	}

	public static String keyName(int key) {
		if (key < 0) {
			return Lang.t("None");
		}
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
	}

	private static List<Module> bound() {
		List<Module> out = new ArrayList<>();
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m.isEnabled() && m.getBind().isBound()) {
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
	public float getY(int screenH) {
		if (posX.get() == DEFAULT_X && posY.get() == DEFAULT_Y) {
			PotionHud potions = VisualClient.get().modules().get(PotionHud.class);
			boolean editor = Minecraft.getInstance().gui.screen() instanceof dev.angelicleader.visual.gui.HudEditorScreen;
			if (potions != null && potions.isEnabled() && (editor || potions.shouldDraw())) {
				return potions.getY(screenH) + potions.getScaledHeight() + 8;
			}
			return 56;
		}
		return super.getY(screenH);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		List<Module> mods = bound();
		List<String[]> rows = new ArrayList<>();
		for (Module m : mods) {
			rows.add(new String[]{m.getName(), keyName(m.getBind().key())});
		}
		if (rows.isEmpty() && preview) {
			rows.add(new String[]{"Crosshair", "X"});
			rows.add(new String[]{"ClickGUI", "Right Shift"});
		}
		float size = 13;
		float rowH = 24;
		float header = 30;
		float w = 180;
		for (String[] r : rows) {
			w = Math.max(w, 14 + Fonts.width(r[0], size, false) + 18 + Fonts.width(r[1], 11, false) + 14 + 12);
		}
		width = w;
		height = header + rows.size() * rowH + 6;
		Render2D.shadow(g, 0, 6, width, height, 10, 18, Theme.SHADOW);
		Render2D.rect(g, 0, 0, width, height, 10, Theme.hudPanel());
		Render2D.outline(g, 0, 0, width, height, 10, 1, Theme.BORDER_HUD);
		Render2D.circle(g, 16, header / 2f, 3.5f, Theme.accent());
		Fonts.draw(g, Lang.t("Hotkeys"), 26, header / 2f - 6.5f, 13, Theme.TEXT, true);
		Render2D.rect(g, 10, header - 1, width - 20, 1, 0, 0x10FFFFFF);
		float y = header + 3;
		for (String[] r : rows) {
			Fonts.draw(g, r[0], 14, y + 6, size, Theme.TEXT, false);
			float kw = Fonts.width(r[1], 11, false) + 14;
			Render2D.rect(g, width - 12 - kw, y + 3, kw, 18, 5, 0x22FFFFFF);
			Render2D.outline(g, width - 12 - kw, y + 3, kw, 18, 5, 1, 0x14FFFFFF);
			Fonts.drawCentered(g, r[1], width - 12 - kw / 2f, y + 7.5f, 11, Theme.TEXT_2, false);
			y += rowH;
		}
	}
}
