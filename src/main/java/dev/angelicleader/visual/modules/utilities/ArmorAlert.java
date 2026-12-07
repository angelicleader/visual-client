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
import net.minecraft.world.item.Items;

import java.util.Arrays;

/** Monitors worn armor pieces (and optional Elytra) and fires a Pulse warning/critical notification with cooldown. */
public class ArmorAlert extends Module {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final String[] SLOT_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};

	public final NumberSetting threshold = add(new NumberSetting("Durability Threshold", 20, 5, 60, 5, "%"));
	public final NumberSetting criticalThreshold = add(new NumberSetting("Critical Threshold", 10, 1, 30, 1, "%"));
	public final NumberSetting cooldown = add(new NumberSetting("Alert Cooldown", 15, 3, 60, 1, "s"));
	public final NumberSetting toastDuration = add(new NumberSetting("Toast Duration", 4.0, 1.5, 8.0, 0.5, "s"));
	public final BoolSetting checkHelmet = add(new BoolSetting("Check Helmet", true));
	public final BoolSetting checkChestplate = add(new BoolSetting("Check Chestplate", true));
	public final BoolSetting checkElytra = add(new BoolSetting("Check Elytra", true)
			.visibleWhen(checkChestplate::isEnabled));
	public final BoolSetting checkLeggings = add(new BoolSetting("Check Leggings", true));
	public final BoolSetting checkBoots = add(new BoolSetting("Check Boots", true));
	public final BoolSetting showExactPoints = add(new BoolSetting("Show Exact Points", true));
	public final BoolSetting playSound = add(new BoolSetting("Warning Sound", true));
	public final NumberSetting soundVolume = add(new NumberSetting("Sound Volume", 70, 10, 100, 5, "%")
			.visibleWhen(playSound::isEnabled));
	public final NumberSetting soundPitch = add(new NumberSetting("Sound Pitch", 0.85, 0.5, 2.0, 0.05)
			.visibleWhen(playSound::isEnabled));

	private final long[] lastAlertMs = {-1L, -1L, -1L, -1L};

	public ArmorAlert() {
		super("Armor Alert", "Notifies you when any worn armor piece drops below the durability threshold", Category.UTILITIES);
	}

	/** Pure check whether slot index (0=Head, 1=Chest, 2=Legs, 3=Feet) is monitored. */
	public boolean isSlotMonitored(int slotIndex, boolean isElytra) {
		return switch (slotIndex) {
			case 0 -> checkHelmet.isEnabled();
			case 1 -> checkChestplate.isEnabled() && (!isElytra || checkElytra.isEnabled());
			case 2 -> checkLeggings.isEnabled();
			case 3 -> checkBoots.isEnabled();
			default -> false;
		};
	}

	/** Formats the detail string for an armor durability alert. */
	public String formatDetail(String slotName, float pct, int remaining, int max) {
		if (showExactPoints.isEnabled()) {
			return slotName + " at " + Math.round(pct) + "% (" + remaining + "/" + max + ")";
		}
		return slotName + " at " + Math.round(pct) + "%";
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc == null ? null : mc.player;
		if (player == null) {
			return;
		}
		long now = System.nanoTime() / 1_000_000L;
		long baseCooldownMs = cooldown.intValue() * 1000L;
		float thresholdPct = threshold.floatValue();
		float criticalPct = Math.min(thresholdPct, criticalThreshold.floatValue());
		long toastMs = Math.round(toastDuration.get() * 1000.0);
		boolean playedSoundThisTick = false;

		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = player.getItemBySlot(SLOTS[i]);
			boolean isElytra = stack.is(Items.ELYTRA);
			if (!isSlotMonitored(i, isElytra) || stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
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
			boolean critical = pct <= criticalPct;
			long effectiveCooldown = critical ? Math.max(2000L, baseCooldownMs / 2L) : baseCooldownMs;
			if (shouldAlert(pct, thresholdPct, now, lastAlertMs[i], effectiveCooldown)) {
				lastAlertMs[i] = now;
				VisualClient vc = VisualClient.get();
				if (vc != null) {
					String label = isElytra ? "Elytra" : SLOT_NAMES[i];
					String title = critical ? "Critical Armor Durability" : "Low Armor Durability";
					Notification.Type type = critical ? Notification.Type.ERROR : Notification.Type.WARNING;
					vc.notifications().push(title, formatDetail(label, pct, remaining, max), type, toastMs);
				}
				if (playSound.isEnabled() && !playedSoundThisTick && mc.getSoundManager() != null) {
					float pitch = critical ? Math.min(2.0f, soundPitch.floatValue() * 1.25f) : soundPitch.floatValue();
					mc.getSoundManager().play(SimpleSoundInstance.forUI(
							SoundEvents.NOTE_BLOCK_BASS.value(), pitch, soundVolume.floatValue() / 100.0f));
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
