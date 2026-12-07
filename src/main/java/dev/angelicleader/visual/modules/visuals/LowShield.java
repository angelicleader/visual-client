package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lowers raised shield position and adjusts its scale in first person, with optional cooldown alert. */
public class LowShield extends Module {
	public final NumberSetting offsetY = add(new NumberSetting("Raised Offset Y", -0.18, -0.5, 0.2, 0.02));
	public final NumberSetting idleOffsetY = add(new NumberSetting("Idle Offset Y", -0.06, -0.5, 0.2, 0.02));
	public final NumberSetting scale = add(new NumberSetting("Scale", 0.85, 0.4, 1.2, 0.05));
	public final BoolSetting onlyWhenBlocking = add(new BoolSetting("Only When Raised", true));
	public final BoolSetting cooldownAlert = add(new BoolSetting("Cooldown Alert", true));

	private ItemStack shieldProbe;
	private boolean wasOnCooldown;

	public LowShield() {
		super("Shield Tweaks", "Lowers raised shield offset, adjusts scale, and alerts on cooldown", Category.VISUALS);
	}

	/** Applies first-person shield offset and scale before the item stack render state is submitted. */
	public void applyTransform(PoseStack poseStack, boolean blocking) {
		if (!shouldTransform(blocking)) {
			return;
		}
		float y = blocking ? offsetY.floatValue() : idleOffsetY.floatValue();
		if (Math.abs(y) > 1e-4f) {
			poseStack.translate(0.0f, y, 0.0f);
		}
		float s = scale.floatValue();
		if (Math.abs(s - 1.0f) > 1e-4f) {
			poseStack.scale(s, s, s);
		}
	}

	public boolean shouldTransform(boolean blocking) {
		return !onlyWhenBlocking.isEnabled() || blocking;
	}

	/** Pure helper detecting rising edge of shield cooldown. */
	public static boolean enteredCooldown(boolean previouslyOnCooldown, boolean currentlyOnCooldown) {
		return !previouslyOnCooldown && currentlyOnCooldown;
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc == null ? null : mc.player;
		if (player == null) {
			wasOnCooldown = false;
			return;
		}
		if (shieldProbe == null) {
			shieldProbe = new ItemStack(Items.SHIELD);
		}
		boolean onCooldown = player.getCooldowns().isOnCooldown(shieldProbe);
		if (cooldownAlert.isEnabled() && enteredCooldown(wasOnCooldown, onCooldown)) {
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				vc.notifications().push("Shield Cooldown", "Your shield was disabled", Notification.Type.WARNING, 3000);
			}
		}
		wasOnCooldown = onCooldown;
	}

	@Override
	protected void onDisable() {
		wasOnCooldown = false;
	}
}
