package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;

/** Clearer view inside water, lava and powder snow: pushes fluid fog back, tints it, and hides the underwater overlay. */
public class NoFluid extends Module {
	public final NumberSetting distance = add(new NumberSetting("Visibility", 96, 16, 256, 8));
	public final BoolSetting water = add(new BoolSetting("Water", true));
	public final NumberSetting waterStart = add(new NumberSetting("Water Start", 0, 0, 64, 2)
			.visibleWhen(water::isEnabled));
	public final BoolSetting customWaterTint = add(new BoolSetting("Water Tint", false)
			.visibleWhen(water::isEnabled));
	public final ColorSetting waterColor = add(new ColorSetting("Water Color", 0xFF3A8BFF)
			.visibleWhen(() -> water.isEnabled() && customWaterTint.isEnabled()));
	public final BoolSetting lava = add(new BoolSetting("Lava", true));
	public final NumberSetting lavaDistance = add(new NumberSetting("Lava Visibility", 96, 8, 256, 8)
			.visibleWhen(lava::isEnabled));
	public final BoolSetting customLavaTint = add(new BoolSetting("Lava Tint", false)
			.visibleWhen(lava::isEnabled));
	public final ColorSetting lavaColor = add(new ColorSetting("Lava Color", 0xFFFF6B2B)
			.visibleWhen(() -> lava.isEnabled() && customLavaTint.isEnabled()));
	public final BoolSetting powderSnow = add(new BoolSetting("Powder Snow", true));
	public final NumberSetting fogDensity = add(new NumberSetting("Fog Density", 100, 0, 100, 5, "%"));
	public final BoolSetting clearSky = add(new BoolSetting("Clear Underwater Sky", true));
	public final BoolSetting overlay = add(new BoolSetting("Hide Overlay", true));

	public NoFluid() {
		super("No Fluid", "Clear view in water and lava", Category.VISUALS);
	}

	public boolean affects(FogType type) {
		return type == FogType.WATER && water.isEnabled()
				|| type == FogType.LAVA && lava.isEnabled()
				|| type == FogType.POWDER_SNOW && powderSnow.isEnabled();
	}

	/** Computes visibility end distance for a given fluid fog type. */
	public float visibilityFor(FogType type) {
		return type == FogType.LAVA ? lavaDistance.floatValue() : distance.floatValue();
	}

	public void apply(FogData fog) {
		apply(fog, FogType.WATER);
	}

	public void apply(FogData fog, FogType type) {
		float vis = visibilityFor(type);
		float start = type == FogType.WATER ? Math.min(waterStart.floatValue(), Math.max(0f, vis - 1f)) : 0f;
		fog.environmentalStart = start;
		fog.environmentalEnd = Math.max(start + 1f, vis);
		if (clearSky.isEnabled()) {
			fog.skyEnd = Math.max(fog.skyEnd, vis);
			fog.cloudEnd = Math.max(fog.cloudEnd, vis);
		}
		fog.color.w *= fogDensity.floatValue() / 100f;
		if (type == FogType.WATER && customWaterTint.isEnabled()) {
			int c = waterColor.argb();
			fog.color.set((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, fog.color.w);
		} else if (type == FogType.LAVA && customLavaTint.isEnabled()) {
			int c = lavaColor.argb();
			fog.color.set((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, fog.color.w);
		}
	}
}
