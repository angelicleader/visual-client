package dev.angelicleader.visual.modules.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Hold or toggle the key to look around your character in third person while the player keeps facing (and walking) the same way.
 * Camera-only: the player's rotation sent to the server is not changed.
 */
public class FreeLook extends Module {
	public final BindSetting key = add(new BindSetting("Free Look Key", InputConstants.KEY_LALT));
	public final ModeSetting activation = add(new ModeSetting("Activation", "Hold", "Hold", "Toggle"));
	public final BoolSetting thirdPerson = add(new BoolSetting("Third Person", true));
	public final ModeSetting perspective = add(new ModeSetting("Camera Side", "Back", "Back", "Front")
			.visibleWhen(thirdPerson::isEnabled));
	public final NumberSetting sensitivity = add(new NumberSetting("Sensitivity", 100, 20, 250, 5, "%"));
	public final BoolSetting invertYaw = add(new BoolSetting("Invert Horizontal", false));
	public final BoolSetting invertPitch = add(new BoolSetting("Invert Vertical", false));
	public final BoolSetting clampPitch = add(new BoolSetting("Clamp Pitch", true));
	public final NumberSetting minPitch = add(new NumberSetting("Min Pitch", -90, -90, 0, 5, "°")
			.visibleWhen(clampPitch::isEnabled));
	public final NumberSetting maxPitch = add(new NumberSetting("Max Pitch", 90, 0, 90, 5, "°")
			.visibleWhen(clampPitch::isEnabled));
	public final BoolSetting rememberAngles = add(new BoolSetting("Remember Angles", false));
	public final BoolSetting smoothTurn = add(new BoolSetting("Smooth Rotation", false));

	private boolean active;
	private boolean toggled;
	private boolean wasKeyDown;
	private boolean hasSavedAngles;
	private float yaw;
	private float pitch;
	private float targetYaw;
	private float targetPitch;
	private CameraType previous;

	public FreeLook() {
		super("Free Look", "Hold the key to look around without turning", Category.UTILITIES);
	}

	/** Called once per frame from the camera; starts/stops free look on key changes. */
	public boolean update() {
		Minecraft mc = Minecraft.getInstance();
		boolean keyDown = isEnabled() && mc != null && mc.player != null && mc.gui.screen() == null && key.isBound() && InputConstants.isKeyDown(key.key());
		boolean held;
		if (activation.is("Toggle")) {
			if (keyDown && !wasKeyDown) {
				toggled = !toggled;
			}
			wasKeyDown = keyDown;
			held = isEnabled() && mc != null && mc.player != null && toggled;
		} else {
			toggled = false;
			wasKeyDown = false;
			held = keyDown;
		}

		if (held && !active) {
			if (!rememberAngles.isEnabled() || !hasSavedAngles) {
				yaw = mc.player.getYRot();
				pitch = mc.player.getXRot();
				if (thirdPerson.isEnabled() && perspective.is("Front")) {
					yaw += 180.0f;
				}
			}
			targetYaw = yaw;
			targetPitch = pitch;
			hasSavedAngles = true;
			previous = mc.options.getCameraType();
			if (thirdPerson.isEnabled() && previous.isFirstPerson()) {
				mc.options.setCameraType(perspective.is("Front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
			}
		} else if (!held && active) {
			if (previous != null) {
				mc.options.setCameraType(previous);
			}
			previous = null;
		}
		if (held && smoothTurn.isEnabled()) {
			yaw += (targetYaw - yaw) * 0.25f;
			pitch += (targetPitch - pitch) * 0.25f;
		}
		active = held;
		return active;
	}

	public boolean isActive() {
		return active;
	}

	/** Mouse movement while active turns only the camera (same 0.15 factor as vanilla scaled by sensitivity). */
	public void turn(double dx, double dy) {
		float scale = 0.15f * (sensitivity.floatValue() / 100.0f);
		float dYaw = (float) dx * scale * (invertYaw.isEnabled() ? -1.0f : 1.0f);
		float dPitch = (float) dy * scale * (invertPitch.isEnabled() ? -1.0f : 1.0f);
		float minP = clampPitch.isEnabled() ? Math.min(minPitch.floatValue(), maxPitch.floatValue()) : -90.0f;
		float maxP = clampPitch.isEnabled() ? Math.max(minPitch.floatValue(), maxPitch.floatValue()) : 90.0f;
		targetYaw += dYaw;
		targetPitch = Mth.clamp(targetPitch + dPitch, minP, maxP);
		if (!smoothTurn.isEnabled()) {
			yaw = targetYaw;
			pitch = targetPitch;
		}
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}

	@Override
	protected void onDisable() {
		toggled = false;
		wasKeyDown = false;
		hasSavedAngles = false;
		if (active) {
			active = false;
			if (previous != null) {
				Minecraft.getInstance().options.setCameraType(previous);
			}
			previous = null;
		}
	}
}
