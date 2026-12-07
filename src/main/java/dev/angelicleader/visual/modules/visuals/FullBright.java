package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.LightmapRenderState;

/** Raises the lightmap floor like night vision or gamma boost, so dark places are visible. Pure lightmap tweak, no effects added. */
public class FullBright extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Night Vision", "Night Vision", "Gamma", "Both"));
	public final NumberSetting strength = add(new NumberSetting("Strength", 100, 10, 100, 5, "%"));
	public final NumberSetting gammaBoost = add(new NumberSetting("Gamma Boost", 1.5, 1.0, 5.0, 0.25, "x")
			.visibleWhen(() -> !mode.is("Night Vision")));
	public final BoolSetting removeDarkness = add(new BoolSetting("Remove Darkness", true));
	public final BoolSetting underwaterBoost = add(new BoolSetting("Underwater Boost", true));
	public final BoolSetting onlyInDarkness = add(new BoolSetting("Only in Caves", false));
	public final NumberSetting darkThreshold = add(new NumberSetting("Light Threshold", 7, 0, 15, 1)
			.visibleWhen(onlyInDarkness::isEnabled));
	public final BoolSetting smoothFade = add(new BoolSetting("Smooth Fade", false));
	public final NumberSetting fadeSpeed = add(new NumberSetting("Fade Speed", 8.0, 1.0, 20.0, 1.0)
			.visibleWhen(smoothFade::isEnabled));

	private float currentFactor;
	private long lastNanos;

	public FullBright() {
		super("Full Bright", "Makes the world bright regardless of light level", Category.VISUALS);
	}

	/** Pure helper computing target strength (0..1) respecting cave light threshold and underwater toggle. */
	public static float targetFactor(float strengthPercent, boolean onlyDark, int localLight, int threshold,
			boolean underwater, boolean boostUnderwater) {
		float base = Math.max(0f, Math.min(1f, strengthPercent / 100f));
		if (onlyDark && localLight > threshold) {
			return 0f;
		}
		if (underwater && !boostUnderwater) {
			return base * 0.25f;
		}
		return base;
	}

	/** Pure frame-rate independent fade step towards target factor. */
	public static float stepFade(float current, float target, double dtSeconds, boolean smooth, double speed) {
		if (!smooth || speed <= 0.0 || dtSeconds <= 0.0) {
			return smooth ? current : target;
		}
		float alpha = (float) (1.0 - Math.exp(-speed * Math.min(0.25, dtSeconds)));
		float next = current + (target - current) * alpha;
		return Math.abs(next - target) < 1e-3f ? target : next;
	}

	@Override
	protected void onEnable() {
		currentFactor = smoothFade.isEnabled() ? 0f : strength.floatValue() / 100f;
		lastNanos = 0L;
	}

	@Override
	protected void onDisable() {
		currentFactor = 0f;
		lastNanos = 0L;
	}

	public void apply(LightmapRenderState state) {
		Minecraft mc = Minecraft.getInstance();
		int localLight = 0;
		boolean underwater = false;
		if (mc != null && mc.player != null && mc.level != null) {
			localLight = mc.level.getMaxLocalRawBrightness(mc.player.blockPosition());
			underwater = mc.player.isUnderWater();
		}
		float target = targetFactor(strength.floatValue(), onlyInDarkness.isEnabled(), localLight,
				darkThreshold.intValue(), underwater, underwaterBoost.isEnabled());
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.0 : Math.min(0.25, (now - lastNanos) / 1e9);
		lastNanos = now;
		currentFactor = smoothFade.isEnabled()
				? stepFade(currentFactor, target, dt, true, fadeSpeed.get())
				: target;

		if (currentFactor <= 0.001f) {
			return;
		}
		if (mode.is("Night Vision") || mode.is("Both")) {
			state.nightVisionEffectIntensity = Math.max(state.nightVisionEffectIntensity, currentFactor);
		}
		if (mode.is("Gamma") || mode.is("Both")) {
			float boosted = 1.0f + (gammaBoost.floatValue() - 1.0f) * currentFactor;
			state.brightness = Math.max(state.brightness, boosted);
		} else {
			state.brightness = Math.max(state.brightness, 1.0f);
		}
		if (removeDarkness.isEnabled()) {
			state.darknessEffectScale = 0f;
		}
	}
}
