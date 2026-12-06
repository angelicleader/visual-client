package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Your armour with durability, bottom right above the hotbar (reference 06:58-07:05). */
public class ArmorHud extends HudModule {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	public ArmorHud() {
		super("Armor HUD", "Your armour and its durability", 1180 / 1920f, 990 / 1080f);
		setDescriptionRu("Ваша броня и её прочность");
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		width = 4 * 22 + 3 * 3 + 16;
		height = 40;
		Render2D.shadow(g, 0, 4, width, height, 8, 14, Theme.SHADOW);
		Render2D.rect(g, 0, 0, width, height, 8, Theme.hudPanel());
		Render2D.outline(g, 0, 0, width, height, 8, 1, Theme.BORDER_HUD);
		if (mc.player == null) {
			return;
		}
		float x = 8;
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player.getItemBySlot(slot);
			Render2D.rect(g, x, 6, 22, 22, 5, 0x10FFFFFF);
			if (!stack.isEmpty()) {
				g.item(stack, (int) x + 3, 9);
				if (stack.isDamageableItem()) {
					float dur = 1f - stack.getDamageValue() / (float) stack.getMaxDamage();
					Fonts.drawCentered(g, Math.round(dur * 100) + "%", x + 11, 29, 8, ColorUtil.healthColor(dur), false);
				}
			}
			x += 25;
		}
	}
}
