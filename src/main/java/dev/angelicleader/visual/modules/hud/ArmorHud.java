package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Your armour, bottom right (trailer 07:00 / 07:20): four item icons in a row with a thin durability line under each. */
public class ArmorHud extends HudModule {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private final BoolSetting durability = add(new BoolSetting("Durability", true));

	public ArmorHud() {
		super("Armor HUD", "Your armour and its durability", 1368 / 1920f, 1022 / 1080f);
		setDescriptionRu("Ваша броня и её прочность");
		setNameRu("Броня");
		setEnabled(true);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		float icon = 20;
		float pitch = 32;
		width = 3 * pitch + icon;
		height = icon + 6;
		// the plate is drawn 8 / 6 px around the icons
		if (mc.player == null) {
			return;
		}
		dev.angelicleader.visual.hud.HudStyle.card(g, -8, -6, width + 16, height + 12, 7);
		float x = 0;
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player.getItemBySlot(slot);
			if (stack.isEmpty() && preview) {
				stack = new ItemStack(switch (slot) {
					case HEAD -> Items.DIAMOND_HELMET;
					case CHEST -> Items.DIAMOND_CHESTPLATE;
					case LEGS -> Items.DIAMOND_LEGGINGS;
					default -> Items.DIAMOND_BOOTS;
				});
			}
			if (!stack.isEmpty()) {
				g.pose().pushMatrix();
				g.pose().translate(x, 0);
				g.pose().scale(icon / 16f, icon / 16f);
				g.item(stack, 0, 0);
				g.pose().popMatrix();
				if (durability.isEnabled()) {
					float d = stack.isDamageableItem() ? 1f - stack.getDamageValue() / (float) stack.getMaxDamage() : 1f;
					Render2D.rect(g, x + 1, icon + 3, icon - 2, 2, 1, 0x40FFFFFF);
					Render2D.rect(g, x + 1, icon + 3, (icon - 2) * d, 2, 1, ColorUtil.lerp(0xFFFF4D5E, 0xFF5EE6E6, d));
				}
			}
			x += pitch;
		}
	}
}
