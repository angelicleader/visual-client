package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Icons;
import dev.angelicleader.visual.gui.Lang;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.CooldownTracker;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.ListCard;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Your item cooldowns (ender pearl, chorus fruit...) as in the trailer 07:00: stopwatch header, item rows with timers. */
public class CooldownsHud extends HudModule {
	public CooldownsHud() {
		super("Cooldowns HUD", "Your item cooldowns", 1564 / 1920f, 622 / 1080f);
		setDescriptionRu("Перезарядка ваших предметов");
		setNameRu("Перезарядка");
		setEnabled(true);
	}

	@Override
	public boolean shouldDraw() {
		return !CooldownTracker.active().isEmpty();
	}

	private static ListCard.Row row(Item item, String time) {
		ItemStack stack = new ItemStack(item);
		return new ListCard.Row(0xFF5BD08A, (g, p) -> {
			g.pose().pushMatrix();
			g.pose().translate(p[0], p[1]);
			g.pose().scale(13 / 16f, 13 / 16f);
			g.item(stack, 0, 0);
			g.pose().popMatrix();
		}, stack.getHoverName().getString(), time, false);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		List<ListCard.Row> rows = new ArrayList<>();
		long now = System.currentTimeMillis();
		for (CooldownTracker.Entry e : CooldownTracker.active()) {
			Item item = BuiltInRegistries.ITEM.getValue(e.group());
			long ms = e.remainingMs(now);
			rows.add(row(item == null ? Items.BARRIER : item, String.format(java.util.Locale.ROOT, "%d:%02d", ms / 60000, ms / 1000 % 60)));
		}
		if (rows.isEmpty() && preview) {
			rows.add(row(Items.ENDER_PEARL, "0:12"));
			rows.add(row(Items.CHORUS_FRUIT, "0:00"));
		}
		String title = Lang.t("Cooldowns");
		width = ListCard.width(title, rows, 150);
		height = ListCard.height(rows);
		ListCard.draw(g, width, height, (gg, p) -> Icons.stopwatch(gg, p[0], p[1], Theme.accent2()), title, rows);
	}
}
