package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.EntityHead;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.hud.HudStyle;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Target HUD, 1:1 with the trailer (07:00 editor frame for size and place, 07:45 for the proportions):
 * a 256x85 dark rounded card at (396, 659) of a 1080p screen - 30 px 2D head at the top left, the name in white
 * and "NNhp" in accent on the same line (18 px), a thick 9 px accent HP bar across the bottom; a separate pill under
 * the card with the target's held item and armour (20 px icons); a 67 px round bubble on the right with an accent
 * progress ring while the target eats / drinks / draws a bow (a shield shows on the left). Display only.
 */
public class TargetHud extends HudModule {
	static final float W = 256;
	static final float H = 85;
	private static final float HEAD = 32;
	private static final float BUBBLE = 67;
	private final BoolSetting blur = add(new BoolSetting("Background Blur", true));
	private final BoolSetting items = add(new BoolSetting("Items & Armor", true));
	private final BoolSetting useProgress = add(new BoolSetting("Use Progress", true));
	private final NumberSetting lifetime = add(new NumberSetting("Target Lifetime", 1, 0, 2, 0.1));

	private final Animation health = new Animation(1, 220, Easing.OUT_CUBIC);
	private final Animation appear = new Animation(0, 180, Easing.OUT_CUBIC);
	private LivingEntity lastTarget;

	public TargetHud() {
		super("Target HUD", "Shows the entity you look at or last hit", 396 / 1920f, 659 / 1080f);
		setDescriptionRu("Цель под прицелом или последняя, по кому вы ударили");
		setNameRu("Таргет HUD");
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
		boolean demo = false;
		if (target == null && preview) {
			target = mc.player;
			demo = true;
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
		height = H + (items.isEnabled() ? 6 + 43 : 0);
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
		if (blur.isEnabled()) {
			HudStyle.card(g, 0, 0, W, H, 10, a);
		} else {
			Render2D.shadow(g, 0, 3, W, H, 10, 12, ColorUtil.multiplyAlpha(Theme.SHADOW, a));
			Render2D.rect(g, 0, 0, W, H, 10, ColorUtil.multiplyAlpha(Theme.HUD_SOLID, a));
		}

		// head 30x30 at (15, 14)
		float hx = 15;
		float hy = 12;
		if (a > 0.5f && !EntityHead.draw(g, target, hx, hy, HEAD)) {
			Render2D.rect(g, hx, hy, HEAD, HEAD, 5, ColorUtil.multiplyAlpha(0x22FFFFFF, a));
		}
		if (target.hurtTime > 0) {
			Render2D.rect(g, hx, hy, HEAD, HEAD, 2, ColorUtil.multiplyAlpha(0x66FF3040, a * target.hurtTime / 10f));
		}

		// name + hp on the head's centre line
		String hp = hpText(target);
		float hpW = Fonts.width(hp, 19, false);
		String name = Fonts.trim(target.getName().getString(), 19, false, W - 58 - hpW - 24);
		float ty = hy + HEAD / 2f - 9.5f;
		Fonts.draw(g, name, 58, ty, 19, ColorUtil.multiplyAlpha(Theme.TEXT, a), false);
		Fonts.drawRight(g, hp, W - 14, ty, 19, ColorUtil.multiplyAlpha(Theme.accent2(), a), false);

		// hp bar: thick accent bar, no visible track (07:45: 17/20 hp leaves the right part empty)
		float bx = 15;
		float by = 60;
		float bw = W - 30;
		float bh = 10;
		Render2D.rect(g, bx, by, bw, bh, bh / 2f, ColorUtil.multiplyAlpha(0x0AFFFFFF, a));
		float fw = (float) (bw * health.get());
		Render2D.rect(g, bx, by, Math.max(bh, fw), bh, bh / 2f, ColorUtil.multiplyAlpha(Theme.accent(), a * (fw <= 0.5f ? 0 : 1)));
		float abs = target.getAbsorptionAmount();
		if (abs > 0) {
			float aw = bw * Math.min(1, abs / Math.max(1, target.getMaxHealth()));
			Render2D.rect(g, bx + bw - aw, by, aw, bh, bh / 2f, ColorUtil.multiplyAlpha(0xCCFFC94D, a));
		}

		// use progress bubble (right) / shield (left)
		// in the HUD editor the bubble is always previewed (as in the reference editor frame 07:00)
		if (preview && !target.isUsingItem()) {
			demo = true;
		}
		if (useProgress.isEnabled() && (target.isUsingItem() || demo)) {
			ItemStack using = demo ? new ItemStack(Items.GOLDEN_APPLE) : target.getUseItem();
			float cy = H / 2f;
			if (using.is(Items.SHIELD)) {
				drawBubble(g, -7 - BUBBLE / 2f, cy, using, 1f, a);
			} else {
				float p = 0.6f;
				if (!demo) {
					int dur = using.getUseDuration(target);
					int full = dur >= 72000 ? 20 : dur; // bows/tridents never finish: full draw = 1 s
					p = full <= 0 ? 0 : Math.min(1f, target.getTicksUsingItem() / (float) full);
				}
				drawBubble(g, W + 7 + BUBBLE / 2f, cy, using, p, a);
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
				float icon = 22;
				float pitch = 32;
				float pw = Math.max(W * 0.6f, (stacks.size() - 1) * pitch + icon + 30);
				float px = (W - pw) / 2f;
				float py = H + 6;
				float ph = 43;
				HudStyle.card(g, px, py, pw, ph, 10, a);
				float ix = px + (pw - ((stacks.size() - 1) * pitch + icon)) / 2f;
				for (ItemStack st : stacks) {
					g.pose().pushMatrix();
					g.pose().translate(ix, py + (ph - icon) / 2f);
					g.pose().scale(icon / 16f, icon / 16f);
					g.item(st, 0, 0);
					g.pose().popMatrix();
					if (st.isDamageableItem() && st.getDamageValue() > 0) {
						float d = 1f - st.getDamageValue() / (float) st.getMaxDamage();
						Render2D.rect(g, ix + 2, py + ph - 8, icon - 4, 2, 1, 0x80000000);
						Render2D.rect(g, ix + 2, py + ph - 8, (icon - 4) * d, 2, 1, ColorUtil.healthColor(d));
					}
					ix += pitch;
				}
			}
		}
	}

	private static void drawBubble(GuiGraphicsExtractor g, float cx, float cy, ItemStack stack, float progress, float a) {
		float r = BUBBLE / 2f;
		int accent = Theme.accent();
		Render2D.shadow(g, cx - r, cy - r, BUBBLE, BUBBLE, r, 10, ColorUtil.multiplyAlpha(ColorUtil.withAlpha(accent, 0x55), a));
		HudStyle.card(g, cx - r, cy - r, BUBBLE, BUBBLE, r, a);
		// ring: dim accent track with the done part bright, drawn as short round segments
		float rr = r - 4;
		int segs = 72;
		for (int i = 0; i < segs; i++) {
			double ang = -Math.PI / 2 + Math.PI * 2 * (i + 0.5) / segs;
			boolean done = (i + 0.5f) / segs <= progress;
			float rx = cx + (float) Math.cos(ang) * rr;
			float ry = cy + (float) Math.sin(ang) * rr;
			Render2D.circle(g, rx, ry, 2.1f, ColorUtil.multiplyAlpha(done ? accent : ColorUtil.withAlpha(accent, 0x55), a));
		}
		float icon = 24;
		g.pose().pushMatrix();
		g.pose().translate(cx - icon / 2f, cy - icon / 2f);
		g.pose().scale(icon / 16f, icon / 16f);
		g.item(stack, 0, 0);
		g.pose().popMatrix();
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
}
