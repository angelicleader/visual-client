package dev.angelicleader.visual.modules.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Hold the key to look around your character in third person while the player keeps facing (and walking) the same way.
 * Camera-only: the player's rotation sent to the server is not changed.
 */
public class FreeLook extends Module {
	public final BindSetting key = add(new BindSetting("Free Look Key", InputConstants.KEY_LALT));
	public final BoolSetting thirdPerson = add(new BoolSetting("Third Person", true));

	private boolean active;
	private float yaw;
	private float pitch;
	private CameraType previous;

	public FreeLook() {
		super("Free Look", "Hold the key to look around without turning", Category.UTILITIES);
		setDescriptionRu("Зажмите клавишу, чтобы осмотреться, не поворачивая персонажа");
		setNameRu("Свободный обзор");
	}

	/** Called once per frame from the camera; starts/stops free look on key changes. */
	public boolean update() {
		Minecraft mc = Minecraft.getInstance();
		boolean held = isEnabled() && mc.player != null && mc.gui.screen() == null && key.isBound() && InputConstants.isKeyDown(key.key());
		if (held && !active) {
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			previous = mc.options.getCameraType();
			if (thirdPerson.isEnabled() && previous.isFirstPerson()) {
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
		} else if (!held && active) {
			if (previous != null) {
				mc.options.setCameraType(previous);
			}
			previous = null;
		}
		active = held;
		return active;
	}

	public boolean isActive() {
		return active;
	}

	/** Mouse movement while active turns only the camera (same 0.15 factor as vanilla). */
	public void turn(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Mth.clamp(pitch + (float) dy * 0.15f, -90, 90);
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}

	@Override
	protected void onDisable() {
		if (active) {
			active = false;
			if (previous != null) {
				Minecraft.getInstance().options.setCameraType(previous);
			}
			previous = null;
		}
	}
}
