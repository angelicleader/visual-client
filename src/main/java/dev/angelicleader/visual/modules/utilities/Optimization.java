package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** Smart FPS power-saving caps when unfocused, minimized, in menus, or idle. */
public class Optimization extends Module {
	public final BoolSetting limitUnfocused = add(new BoolSetting("Cap When Unfocused", true));
	public final NumberSetting unfocusedFps = add(new NumberSetting("Unfocused FPS", 15, 1, 60, 1)
			.visibleWhen(limitUnfocused::isEnabled));
	public final BoolSetting limitMinimized = add(new BoolSetting("Cap When Minimized", true));
	public final NumberSetting minimizedFps = add(new NumberSetting("Minimized FPS", 5, 1, 30, 1)
			.visibleWhen(limitMinimized::isEnabled));
	public final BoolSetting limitInMenu = add(new BoolSetting("Cap in Menus", false));
	public final NumberSetting menuFps = add(new NumberSetting("Menu FPS", 60, 15, 144, 5)
			.visibleWhen(limitInMenu::isEnabled));
	public final BoolSetting limitWhenIdle = add(new BoolSetting("Idle Power Save", false));
	public final NumberSetting idleDelay = add(new NumberSetting("Idle Delay", 30, 5, 180, 5, "s")
			.visibleWhen(limitWhenIdle::isEnabled));
	public final NumberSetting idleFps = add(new NumberSetting("Idle FPS", 30, 5, 60, 5)
			.visibleWhen(limitWhenIdle::isEnabled));

	private double lastPlayerX = Double.NaN;
	private double lastPlayerZ = Double.NaN;
	private float lastYaw = Float.NaN;
	private float lastPitch = Float.NaN;
	private long lastActivityMs = System.currentTimeMillis();

	public Optimization() {
		super("Optimization", "Lower FPS while the window is unfocused", Category.UTILITIES);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) {
			return;
		}
		double px = mc.player.getX();
		double pz = mc.player.getZ();
		float yaw = mc.player.getYRot();
		float pitch = mc.player.getXRot();
		if (Double.isNaN(lastPlayerX)
				|| Math.abs(px - lastPlayerX) > 1e-4
				|| Math.abs(pz - lastPlayerZ) > 1e-4
				|| Math.abs(yaw - lastYaw) > 0.05f
				|| Math.abs(pitch - lastPitch) > 0.05f) {
			lastPlayerX = px;
			lastPlayerZ = pz;
			lastYaw = yaw;
			lastPitch = pitch;
			lastActivityMs = System.currentTimeMillis();
		}
	}

	public boolean isIdleNow(long nowMs) {
		if (!limitWhenIdle.isEnabled()) {
			return false;
		}
		return (nowMs - lastActivityMs) >= idleDelay.intValue() * 1000L;
	}

	public int limit(int vanilla, boolean focused) {
		return limit(vanilla, focused, false, false, false);
	}

	/** Pure FPS limit evaluator combining unfocused, minimized, menu, and idle caps. */
	public int limit(int vanilla, boolean focused, boolean minimized, boolean inMenu, boolean idle) {
		int cap = vanilla;
		if (minimized && limitMinimized.isEnabled()) {
			cap = Math.min(cap, minimizedFps.intValue());
		} else if (!focused && limitUnfocused.isEnabled()) {
			cap = Math.min(cap, unfocusedFps.intValue());
		}
		if (inMenu && limitInMenu.isEnabled()) {
			cap = Math.min(cap, menuFps.intValue());
		}
		if (idle && limitWhenIdle.isEnabled()) {
			cap = Math.min(cap, idleFps.intValue());
		}
		return Math.max(1, cap);
	}

	@Override
	protected void onEnable() {
		lastActivityMs = System.currentTimeMillis();
		lastPlayerX = Double.NaN;
	}
}
