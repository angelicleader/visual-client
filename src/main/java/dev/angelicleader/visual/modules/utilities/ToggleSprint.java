package dev.angelicleader.visual.modules.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Classic QoL toggle sprint (holds sprint automatically while moving forward) with optional toggle sneak. */
public class ToggleSprint extends Module {
	public final BoolSetting sprint = add(new BoolSetting("Toggle Sprint", true));
	public final BoolSetting toggleSneak = add(new BoolSetting("Toggle Sneak", false));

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

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.options == null) {
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gui.screen() != null) {
			releaseTemporary(mc);
			prevShiftPhysical = false;
			return;
		}

		// Handle Toggle Sneak edge detection first so sprint respects sneaking state
		if (toggleSneak.isEnabled()) {
			boolean physicalShift = isPhysicalKeyDown(mc.options.keyShift);
			sneakToggled = nextToggleState(sneakToggled, physicalShift, prevShiftPhysical);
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
		if (sprint.isEnabled()) {
			boolean movingForward = mc.options.keyUp.isDown()
					|| (player.input != null && player.input.hasForwardImpulse());
			boolean sneaking = sneakToggled || player.isShiftKeyDown();
			if (movingForward && !sneaking && !player.isUsingItem()) {
				mc.options.keySprint.setDown(true);
				sprintForced = true;
				boolean canSprintFood = player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly;
				if (!player.isSprinting() && !player.horizontalCollision && canSprintFood) {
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

	private void releaseTemporary(Minecraft mc) {
		if (sprintForced) {
			mc.options.keySprint.setDown(false);
			sprintForced = false;
		}
		if (sneakForced) {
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
		sneakToggled = false;
		sneakForced = false;
		prevShiftPhysical = false;
	}
}
