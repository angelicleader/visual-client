package dev.angelicleader.visual.render;

import net.minecraft.client.Minecraft;

/**
 * Size unit of the client UI: 1 sp = 2 physical pixels at the reference 1920x1080 (960x540 sp), independent of the
 * vanilla GUI scale. Multiply sp by {@link #spToGui()} to get GUI units.
 */
public final class Ui {
	private Ui() {
	}

	/** GUI units per pixel of a 1920x1080 reference frame (the unit used by the reference video measurements). */
	public static float px() {
		return spToGui() / 2f;
	}

	public static float spToGui() {
		int gs = Minecraft.getInstance().getWindow().getGuiScale();
		return 2f / Math.max(1, gs);
	}
}
