package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Target HUD after the reference (07:11-07:16, 07:38-07:48): 230x48 acrylic card with a 26 px head, nickname,
 * "17hp" in light accent on the right, full-width 5 px gradient HP bar; a separate floating pill below with the
 * target's hands + armour; a round use-progress bubble on the right while the target eats / drinks / draws a bow,
 * a shield badge on the left while it blocks. Display only: the target is just the entity you look at / last hit.
 */
public class TargetHud extends HudModule {
	private static final float W = 230;
	private static final float H = 48;
	private final BoolSetting items = add(new BoolSetting("Items & Armor", true));
	private final BoolSetting useProgress = add(new BoolSetting("Use Progress", true));
	private final NumberSetting lifetime = add(new NumberSetting("Target Lifetime", 1.5, 0, 5, 0.1));

	private final Animation health = new Animation(1, 220, Easing.OUT_CUBIC);
	private final Animation appear = new Animation(0, 180, Easing.OUT_CUBIC);
	private LivingEntity lastTarget;

	public TargetHud() {
		super("Target HUD", "Shows the entity you look at or last hit", (960 - W / 2f) / 1920f, 610 / 1080f);
		setDescriptionRu("Цель под прицелом или последняя, по кому вы ударили");
		setEnabled(true);
	}

	public long lingerMs() {
		return (long) (lifetime.get() * 1000);
	}

	@Override
	public boolean shouldDraw() {
		return VisualClient.get().targets().getTarget() != null || appear.get() > 0.01;
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		LivingEntity target = VisualClient.get().targets().getTarget();
		if (target == null && preview) {
			target = mc.player;
		}
		appear.animateTo(target != null ? 1 : 0);
		if (target != null && target != lastTarget) {
			health.snapTo(fraction(target));
			lastTarget = target;
		}
		if (target == null) {
			target = lastTarget;
		}
		width = W;
		height = H + (items.isEnabled() ? 5 + 24 : 0);
		float a = (float) appear.get();
		if (target == null || a <= 0.01f) {
			return;
		}
		health.animateTo(fraction(target));

		g.pose().pushMatrix();
		float s = 0.96f + 0.04f * a;
		g.pose().translate(W / 2f, H / 2f);
		g.pose().scale(s, s);
		g.pose().translate(-W / 2f, -H / 2f);

		// card
		Render2D.shadow(g, 0, 8, W, H, 10, 24, ColorUtil.multiplyAlpha(0x66000000, a));
		Render2D.rect(g, 0, 0, W, H, 10, ColorUtil.multiplyAlpha(Theme.HUD, a));
		Render2D.outline(g, 0, 0, W, H, 10, 1, ColorUtil.multiplyAlpha(Theme.BORDER_HUD, a));

		// head 26x26 at (10, 6)
		float hx = 10;
		float hy = 6;
		float hs = 26;
		if (a > 0.5f) {
			if (target instanceof AbstractClientPlayer player) {
				g.pose().pushMatrix();
				g.pose().translate(hx, hy);
				g.pose().scale(hs / 8f, hs / 8f);
				PlayerFaceExtractor.extractRenderState(g, player.getSkin(), 0, 0, 8);
				g.pose().popMatrix();
			} else {
				Render2D.rect(g, hx, hy, hs, hs, 4, ColorUtil.multiplyAlpha(0x14FFFFFF, a));
				drawEntity(g, target, hx, hy, hs);
			}
		}
		if (target.hurtTime > 0) {
			Render2D.rect(g, hx, hy, hs, hs, 4, ColorUtil.multiplyAlpha(0x66FF3040, a * target.hurtTime / 10f));
		}

		// nickname + hp
		String hp = hpText(target);
		float hpW = Fonts.width(hp, 12, false);
		String name = Fonts.trim(target.getName().getString(), 13, true, W - 44 - hpW - 20);
		Fonts.draw(g, name, 44, 10, 13, ColorUtil.multiplyAlpha(Theme.TEXT, a), true);
		Fonts.drawRight(g, hp, W - 12, 11, 12, ColorUtil.multiplyAlpha(Theme.accent2(), a), false);

		// hp bar 210x5 at (10, 38)
		float bx = 10;
		float by = 37;
		float bw = W - 20;
		float bh = 5;
		Render2D.rect(g, bx, by, bw, bh, 2.5f, ColorUtil.multiplyAlpha(0x14FFFFFF, a));
		float fw = (float) (bw * health.get());
		Render2D.horizontalGradient(g, bx, by, fw, bh, 2.5f, ColorUtil.multiplyAlpha(Theme.accent(), a), ColorUtil.multiplyAlpha(Theme.accent2(), a));
		float abs = target.getAbsorptionAmount();
		if (abs > 0) {
			float aw = bw * Math.min(1, abs / Math.max(1, target.getMaxHealth()));
			Render2D.rect(g, bx + bw - aw, by, aw, bh, 2.5f, ColorUtil.multiplyAlpha(0xCCFFC94D, a));
		}

		// use progress bubble (right) / shield badge (left)
		if (useProgress.isEnabled() && target.isUsingItem()) {
			ItemStack using = target.getUseItem();
			float cx = W + 8 + 21;
			float cy = H / 2f;
			if (using.is(Items.SHIELD)) {
				drawBubble(g, -8 - 21, cy, using, 1f, a);
			} else {
				int dur = using.getUseDuration(target);
				int full = dur >= 72000 ? 20 : dur; // bows/tridents never finish: full draw = 1 s
				float p = full <= 0 ? 0 : Math.min(1f, target.getTicksUsingItem() / (float) full);
				drawBubble(g, cx, cy, using, p, a);
			}
		}
		g.pose().popMatrix();

		// equipment pill under the card
		if (items.isEnabled() && a > 0.5f) {
			List<ItemStack> stacks = new ArrayList<>();
			for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
					EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				ItemStack st = target.getItemBySlot(slot);
				if (!st.isEmpty()) {
					stacks.add(st);
				}
			}
			if (!stacks.isEmpty()) {
				float pw = stacks.size() * 16 + (stacks.size() - 1) * 5 + 16;
				float px = (W - pw) / 2f;
				float py = H + 5;
				Render2D.rect(g, px, py, pw, 24, 6, ColorUtil.multiplyAlpha(Theme.HUD_SUB, a));
				Render2D.outline(g, px, py, pw, 24, 6, 1, ColorUtil.multiplyAlpha(0x0FFFFFFF, a));
				float ix = px + 8;
				for (ItemStack st : stacks) {
					g.item(st, (int) ix, (int) py + 4);
					if (st.isDamageableItem() && st.getDamageValue() > 0) {
						float d = 1f - st.getDamageValue() / (float) st.getMaxDamage();
						Render2D.rect(g, ix + 1, py + 20, 14, 2, 1, 0xFF000000);
						Render2D.rect(g, ix + 1, py + 20, 14 * d, 2, 1, ColorUtil.healthColor(d));
					}
					ix += 21;
				}
			}
		}
	}

	private static void drawBubble(GuiGraphicsExtractor g, float cx, float cy, ItemStack stack, float progress, float a) {
		Render2D.circle(g, cx, cy, 21, ColorUtil.multiplyAlpha(0xD915141F, a));
		Render2D.outline(g, cx - 21, cy - 21, 42, 42, 21, 1, ColorUtil.multiplyAlpha(0x14FFFFFF, a));
		// ring: 36 short segments, the done part in accent
		int segs = 36;
		for (int i = 0; i < segs; i++) {
			double ang = -Math.PI / 2 + Math.PI * 2 * (i + 0.5) / segs;
			boolean done = (i + 0.5f) / segs <= progress;
			float rx = cx + (float) Math.cos(ang) * 18.5f;
			float ry = cy + (float) Math.sin(ang) * 18.5f;
			Render2D.circle(g, rx, ry, 1.5f, ColorUtil.multiplyAlpha(done ? Theme.accent() : 0x22FFFFFF, a));
		}
		g.pose().pushMatrix();
		g.pose().translate(cx - 10, cy - 10);
		g.pose().scale(20 / 16f, 20 / 16f);
		g.item(stack, 0, 0);
		g.pose().popMatrix();
	}

	/** Mob preview in the head box. Picture-in-picture renders ignore the pose, so map the box to screen space. */
	private static void drawEntity(GuiGraphicsExtractor g, LivingEntity e, float x, float y, float size) {
		Matrix3x2f m = new Matrix3x2f(g.pose());
		Vector2f p0 = m.transformPosition(x, y, new Vector2f());
		Vector2f p1 = m.transformPosition(x + size, y + size, new Vector2f());
		int x0 = Math.round(p0.x);
		int y0 = Math.round(p0.y);
		int x1 = Math.round(p1.x);
		int y1 = Math.round(p1.y);
		float boxH = y1 - y0;
		float eh = Math.max(0.4f, Math.max(e.getBbHeight(), e.getBbWidth()));
		int scale = Math.max(2, Math.round(boxH * 0.9f / eh));
		InventoryScreen.extractEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, scale, 0.0625f, (x0 + x1) / 2f, (y0 + y1) / 2f, e);
	}

	static String hpText(LivingEntity e) {
		float hp = e.getHealth();
		if (Float.isNaN(hp) || e.getMaxHealth() <= 0) {
			return "—";
		}
		return Math.round(hp) + "hp";
	}

	private static float fraction(LivingEntity e) {
		float max = e.getMaxHealth();
		if (max <= 0 || Float.isNaN(e.getHealth())) {
			return 0;
		}
		return Math.max(0, Math.min(1, e.getHealth() / max));
	}

	@SuppressWarnings("unused")
	private static String fmt(float v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}
}
