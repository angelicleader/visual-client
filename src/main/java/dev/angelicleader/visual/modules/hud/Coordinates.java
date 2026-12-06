package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** XYZ (+ the other dimension's coordinates) and facing. */
public class Coordinates extends HudModule {
	private final BoolSetting otherDim = add(new BoolSetting("Nether Coords", true));

	public Coordinates() {
		super("Coordinates", "Your position", 16 / 1920f, 1000 / 1080f);
		setDescriptionRu("Ваши координаты");
		setNameRu("Координаты");
		setEnabled(true);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		double x = mc.player.getX();
		double y = mc.player.getY();
		double z = mc.player.getZ();
		String main = String.format(Locale.ROOT, "%.0f, %.0f, %.0f", x, y, z);
		String other = null;
		if (otherDim.isEnabled() && mc.level != null) {
			if (mc.level.dimension() == Level.NETHER) {
				other = String.format(Locale.ROOT, (dev.angelicleader.visual.gui.Lang.russian() ? "Верхний мир" : "Overworld") + " %.0f, %.0f", x * 8, z * 8);
			} else if (mc.level.dimension() == Level.OVERWORLD) {
				other = String.format(Locale.ROOT, (dev.angelicleader.visual.gui.Lang.russian() ? "Незер" : "Nether") + " %.0f, %.0f", x / 8, z / 8);
			}
		}
		String facing = mc.player.getDirection().getName();
		if (dev.angelicleader.visual.gui.Lang.russian()) {
			facing = switch (facing) {
				case "north" -> "Север";
				case "south" -> "Юг";
				case "west" -> "Запад";
				case "east" -> "Восток";
				default -> facing;
			};
		}
		facing = facing.substring(0, 1).toUpperCase(Locale.ROOT) + facing.substring(1);
		float size = 13;
		float label = Fonts.width("XYZ", size, true);
		float body = Math.max(Fonts.width(main, size, false), other == null ? 0 : Fonts.width(other, 11, false));
		width = 12 + label + 8 + body + 12 + Fonts.width(facing, 11, false) + 12;
		height = other == null ? 30 : 44;
		dev.angelicleader.visual.hud.HudStyle.card(g, 0, 0, width, height, 7);
		Fonts.draw(g, "XYZ", 12, 9, size, Theme.accent2(), true);
		float tx = 12 + label + 8;
		Fonts.draw(g, main, tx, 9, size, Theme.TEXT, false);
		if (other != null) {
			Fonts.draw(g, other, tx, 26, 11, Theme.TEXT_2, false);
		}
		Fonts.drawRight(g, facing, width - 12, 10, 11, Theme.TEXT_3, false);
	}
}
