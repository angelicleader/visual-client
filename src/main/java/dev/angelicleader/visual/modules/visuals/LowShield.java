package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lowers raised shield position, tilts and scales it in first person, with optional cooldown & ready alerts. */
public class LowShield extends Module {
	public final BoolSetting onlyWhenBlocking = add(new BoolSetting("Only When Raised", true));
	public final NumberSetting offsetY = add(new NumberSetting("Raised Offset Y", -0.18, -0.5, 0.2, 0.02));
	public final NumberSetting idleOffsetY = add(new NumberSetting("Idle Offset Y", -0.06, -0.5, 0.2, 0.02)
			.visibleWhen(() -> !onlyWhenBlocking.isEnabled()));
	public final NumberSetting offsetX = add(new NumberSetting("Offset X", 0.0, -0.4, 0.4, 0.02));
	public final NumberSetting offsetZ = add(new NumberSetting("Offset Z", 0.0, -0.4, 0.4, 0.02));
	public final NumberSetting scale = add(new NumberSetting("Scale", 0.85, 0.4, 1.2, 0.05));
	public final NumberSetting idleScale = add(new NumberSetting("Idle Scale", 0.85, 0.4, 1.2, 0.05)
			.visibleWhen(() -> !onlyWhenBlocking.isEnabled()));
	public final NumberSetting tiltAngle = add(new NumberSetting("Tilt Angle", 0, -45, 45, 5, "°"));
	public final BoolSetting hideWhenIdle = add(new BoolSetting("Hide When Idle", false));
	public final BoolSetting offhandOnly = add(new BoolSetting("Off Hand Only", false));
	public final BoolSetting cooldownAlert = add(new BoolSetting("Cooldown Alert", true));
	public final BoolSetting cooldownSound = add(new BoolSetting("Cooldown Sound", true).visibleWhen(cooldownAlert::isEnabled));
	public final BoolSetting readyAlert = add(new BoolSetting("Ready Alert", false).visibleWhen(cooldownAlert::isEnabled));

	private ItemStack shieldProbe;
	private boolean wasOnCooldown;

	public LowShield() {
		super("Shield Tweaks", "Lowers raised shield offset, adjusts scale, and alerts on cooldown", Category.VISUALS);
	}

	/** Whether this shield should be hidden completely in first person. */
	public boolean shouldHide(InteractionHand hand, boolean blocking) {
		if (offhandOnly.isEnabled() && hand != InteractionHand.OFF_HAND) {
			return false;
		}
		return hideWhenIdle.isEnabled() && !blocking;
	}

	/** Applies first-person shield offset, tilt and scale before the item stack render state is submitted. */
	public void applyTransform(PoseStack poseStack, boolean blocking) {
		applyTransform(poseStack, InteractionHand.OFF_HAND, blocking);
	}

	/** Applies first-person shield offset, tilt and scale respecting hand filter. */
	public void applyTransform(PoseStack poseStack, InteractionHand hand, boolean blocking) {
		if (offhandOnly.isEnabled() && hand != InteractionHand.OFF_HAND) {
			return;
		}
		if (!shouldTransform(blocking)) {
			return;
		}
		float x = offsetX.floatValue() * (hand == InteractionHand.OFF_HAND ? -1f : 1f);
		float y = blocking ? offsetY.floatValue() : idleOffsetY.floatValue();
		float z = offsetZ.floatValue();
		if (Math.abs(x) > 1e-4f || Math.abs(y) > 1e-4f || Math.abs(z) > 1e-4f) {
			poseStack.translate(x, y, z);
		}
		float tilt = tiltAngle.floatValue();
		if (Math.abs(tilt) > 1e-4f) {
			poseStack.rotateDegrees(Axis.ZP, tilt * (hand == InteractionHand.OFF_HAND ? -1f : 1f));
		}
		float s = blocking ? scale.floatValue() : idleScale.floatValue();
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

	/** Pure helper detecting falling edge of shield cooldown (shield ready again). */
	public static boolean exitedCooldown(boolean previouslyOnCooldown, boolean currentlyOnCooldown) {
		return previouslyOnCooldown && !currentlyOnCooldown;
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
		if (cooldownAlert.isEnabled()) {
			if (enteredCooldown(wasOnCooldown, onCooldown)) {
				VisualClient vc = VisualClient.get();
				if (vc != null) {
					vc.notifications().push("Shield Cooldown", "Your shield was disabled", Notification.Type.WARNING, 3000);
				}
				if (cooldownSound.isEnabled() && mc.getSoundManager() != null) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SHIELD_BREAK.value(), 1.0f, 0.65f));
				}
			} else if (readyAlert.isEnabled() && exitedCooldown(wasOnCooldown, onCooldown)) {
				VisualClient vc = VisualClient.get();
				if (vc != null) {
					vc.notifications().push("Shield Ready", "Your shield is ready to block again", Notification.Type.SUCCESS, 2200);
				}
			}
		}
		wasOnCooldown = onCooldown;
	}

	@Override
	protected void onDisable() {
		wasOnCooldown = false;
	}
}
