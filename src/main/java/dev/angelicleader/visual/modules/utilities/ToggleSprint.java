package dev.angelicleader.visual.modules.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Classic QoL toggle sprint (holds sprint automatically while moving forward) with optional toggle sneak and status toasts. */
public class ToggleSprint extends Module {
	public final BoolSetting sprint = add(new BoolSetting("Toggle Sprint", true));
	public final BoolSetting keyTogglesSprint = add(new BoolSetting("Sprint Key Toggles", false)
			.visibleWhen(sprint::isEnabled));
	public final BoolSetting sprintInWater = add(new BoolSetting("Sprint in Water", true)
			.visibleWhen(sprint::isEnabled));
	public final BoolSetting sprintWhileFlying = add(new BoolSetting("Sprint While Flying", true)
			.visibleWhen(sprint::isEnabled));
	public final BoolSetting holdWhileUsing = add(new BoolSetting("Hold Key While Using", false)
			.visibleWhen(sprint::isEnabled));
	public final BoolSetting toggleSneak = add(new BoolSetting("Toggle Sneak", false));
	public final BoolSetting keepSneakInGui = add(new BoolSetting("Keep Sneak in Menus", false)
			.visibleWhen(toggleSneak::isEnabled));
	public final BoolSetting untoggleSneakOnFly = add(new BoolSetting("Untoggle Sneak on Fly", true)
			.visibleWhen(toggleSneak::isEnabled));
	public final BoolSetting statusToast = add(new BoolSetting("Toggle Status Toast", false));

	private boolean sprintToggled = true;
	private boolean prevSprintPhysical;
	private boolean sprintForced;
	private boolean sneakToggled;
	private boolean sneakForced;
	private boolean prevShiftPhysical;

	public ToggleSprint() {
		super("Toggle Sprint", "Automatically sprints while moving forward with optional toggle sneak", Category.UTILITIES);
	}

	public boolean isSneakToggled() {
		return sneakToggled;
	}

	public boolean isSprintActive() {
		return sprint.isEnabled() && (!keyTogglesSprint.isEnabled() || sprintToggled);
	}

	/** Pure condition check deciding whether forced auto-sprint should engage this tick. */
	public boolean shouldAutoSprint(boolean movingForward, boolean sneaking, boolean usingItem, boolean inWater, boolean flying) {
		if (!isSprintActive() || !movingForward || sneaking) {
			return false;
		}
		if (usingItem && !holdWhileUsing.isEnabled()) {
			return false;
		}
		if (inWater && !sprintInWater.isEnabled()) {
			return false;
		}
		if (flying && !sprintWhileFlying.isEnabled()) {
			return false;
		}
		return true;
	}

	private void pushStatusToast(String label, boolean active) {
		if (!statusToast.isEnabled()) {
			return;
		}
		VisualClient vc = VisualClient.get();
		if (vc != null) {
			vc.notifications().push("Toggle Sprint", label + (active ? " ON" : " OFF"), Notification.Type.INFO, 1600);
		}
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.options == null) {
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gui.screen() != null) {
			releaseTemporary(mc, keepSneakInGui.isEnabled());
			prevShiftPhysical = false;
			prevSprintPhysical = false;
			return;
		}

		// Optional sprint toggle key edge detection
		if (sprint.isEnabled() && keyTogglesSprint.isEnabled()) {
			boolean physicalSprint = isPhysicalKeyDown(mc.options.keySprint);
			boolean next = nextToggleState(sprintToggled, physicalSprint, prevSprintPhysical);
			if (next != sprintToggled) {
				sprintToggled = next;
				pushStatusToast("Auto Sprint", sprintToggled);
			}
			prevSprintPhysical = physicalSprint;
		} else {
			sprintToggled = true;
			prevSprintPhysical = false;
		}

		// Handle Toggle Sneak edge detection first so sprint respects sneaking state
		if (toggleSneak.isEnabled()) {
			if (untoggleSneakOnFly.isEnabled() && player.getAbilities().flying && sneakToggled) {
				sneakToggled = false;
				pushStatusToast("Toggle Sneak", false);
			}
			boolean physicalShift = isPhysicalKeyDown(mc.options.keyShift);
			boolean nextSneak = nextToggleState(sneakToggled, physicalShift, prevShiftPhysical);
			if (nextSneak != sneakToggled) {
				sneakToggled = nextSneak;
				pushStatusToast("Toggle Sneak", sneakToggled);
			}
			prevShiftPhysical = physicalShift;
			if (sneakToggled) {
				mc.options.keyShift.setDown(true);
				sneakForced = true;
			} else if (sneakForced) {
				mc.options.keyShift.setDown(false);
				sneakForced = false;
			}
		} else {
			if (sneakForced) {
				mc.options.keyShift.setDown(isPhysicalKeyDown(mc.options.keyShift));
				sneakForced = false;
			}
			sneakToggled = false;
			prevShiftPhysical = false;
		}

		// Handle Toggle Sprint
		if (isSprintActive()) {
			boolean movingForward = mc.options.keyUp.isDown()
					|| (player.input != null && player.input.hasForwardImpulse());
			boolean sneaking = sneakToggled || player.isShiftKeyDown();
			if (shouldAutoSprint(movingForward, sneaking, player.isUsingItem(), player.isInWater(), player.getAbilities().flying)) {
				mc.options.keySprint.setDown(true);
				sprintForced = true;
				boolean canSprintFood = player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly;
				if (!player.isSprinting() && !player.horizontalCollision && !player.isUsingItem() && canSprintFood) {
					player.setSprinting(true);
				}
			} else if (sprintForced) {
				mc.options.keySprint.setDown(isPhysicalKeyDown(mc.options.keySprint));
				sprintForced = false;
			}
		} else if (sprintForced) {
			mc.options.keySprint.setDown(isPhysicalKeyDown(mc.options.keySprint));
			sprintForced = false;
		}
	}

	private void releaseTemporary(Minecraft mc, boolean preserveSneakState) {
		if (sprintForced) {
			mc.options.keySprint.setDown(false);
			sprintForced = false;
		}
		if (sneakForced && !preserveSneakState) {
			mc.options.keyShift.setDown(false);
			sneakForced = false;
		}
	}

	private static boolean isPhysicalKeyDown(KeyMapping mapping) {
		if (mapping == null || mapping.isUnbound()) {
			return false;
		}
		InputConstants.Key key = InputConstants.getKey(mapping.saveString());
		if (key.getType() == InputConstants.Type.KEYBOARD && key.getValue() != InputConstants.UNKNOWN.getValue()) {
			return InputConstants.isKeyDown(key.getValue());
		}
		return false;
	}

	/** Pure helper: flips toggle state on a key rising edge. */
	public static boolean nextToggleState(boolean currentToggled, boolean keyDown, boolean wasKeyDown) {
		return (keyDown && !wasKeyDown) ? !currentToggled : currentToggled;
	}

	@Override
	protected void onEnable() {
		sprintToggled = true;
	}

	@Override
	protected void onDisable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.options != null) {
			if (sprintForced) {
				mc.options.keySprint.setDown(isPhysicalKeyDown(mc.options.keySprint));
			}
			if (sneakForced) {
				mc.options.keyShift.setDown(isPhysicalKeyDown(mc.options.keyShift));
			}
		}
		sprintForced = false;
		sprintToggled = true;
		prevSprintPhysical = false;
		sneakToggled = false;
		sneakForced = false;
		prevShiftPhysical = false;
	}
}
