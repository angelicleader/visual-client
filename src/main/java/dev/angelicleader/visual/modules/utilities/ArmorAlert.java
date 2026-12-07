package dev.angelicleader.visual.modules.utilities;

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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

/** Monitors worn armor pieces and fires a Pulse warning notification with cooldown when durability gets low. */
public class ArmorAlert extends Module {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final String[] SLOT_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};

	public final NumberSetting threshold = add(new NumberSetting("Durability Threshold", 20, 5, 60, 5, "%"));
	public final NumberSetting cooldown = add(new NumberSetting("Alert Cooldown", 15, 3, 60, 1, "s"));
	public final BoolSetting playSound = add(new BoolSetting("Warning Sound", true));

	private final long[] lastAlertMs = {-1L, -1L, -1L, -1L};

	public ArmorAlert() {
		super("Armor Alert", "Notifies you when any worn armor piece drops below the durability threshold", Category.UTILITIES);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc == null ? null : mc.player;
		if (player == null) {
			return;
		}
		long now = System.nanoTime() / 1_000_000L;
		long cooldownMs = cooldown.intValue() * 1000L;
		float thresholdPct = threshold.floatValue();
		boolean playedSoundThisTick = false;

		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = player.getItemBySlot(SLOTS[i]);
			if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
				lastAlertMs[i] = -1L;
				continue;
			}
			int max = stack.getMaxDamage();
			int remaining = Math.max(0, max - stack.getDamageValue());
			float pct = durabilityPercent(stack.getDamageValue(), max);
			if (pct > thresholdPct) {
				lastAlertMs[i] = -1L;
				continue;
			}
			if (shouldAlert(pct, thresholdPct, now, lastAlertMs[i], cooldownMs)) {
				lastAlertMs[i] = now;
				VisualClient vc = VisualClient.get();
				if (vc != null) {
					String detail = SLOT_NAMES[i] + " at " + Math.round(pct) + "% (" + remaining + "/" + max + ")";
					vc.notifications().push("Low Armor Durability", detail, Notification.Type.WARNING, 4000);
				}
				if (playSound.isEnabled() && !playedSoundThisTick && mc.getSoundManager() != null) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.85f, 0.7f));
					playedSoundThisTick = true;
				}
			}
		}
	}

	/** Pure helper: remaining durability percentage in [0, 100]. */
	public static float durabilityPercent(int damage, int maxDamage) {
		if (maxDamage <= 0) {
			return 100.0f;
		}
		float remaining = Math.max(0, maxDamage - Math.max(0, damage));
		return Math.max(0.0f, Math.min(100.0f, (remaining * 100.0f) / maxDamage));
	}

	/** Pure helper: true when durability is at/below threshold and the alert cooldown has elapsed. */
	public static boolean shouldAlert(float durabilityPct, float thresholdPct, long nowMs, long lastAlertMs, long cooldownMs) {
		if (durabilityPct > thresholdPct) {
			return false;
		}
		return lastAlertMs < 0L || (nowMs - lastAlertMs) >= Math.max(0L, cooldownMs);
	}

	@Override
	protected void onDisable() {
		Arrays.fill(lastAlertMs, -1L);
	}
}
