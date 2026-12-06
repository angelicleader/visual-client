package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;

/** Clearer view inside water and lava: pushes the fluid fog back and hides the underwater overlay. */
public class NoFluid extends Module {
	public final NumberSetting distance = add(new NumberSetting("Visibility", 96, 16, 256, 8));
	public final BoolSetting water = add(new BoolSetting("Water", true));
	public final BoolSetting lava = add(new BoolSetting("Lava", true));
	public final BoolSetting overlay = add(new BoolSetting("Hide Overlay", true));

	public NoFluid() {
		super("No Fluid", "Clear view in water and lava", Category.VISUALS);
		setDescriptionRu("Чистый обзор в воде и лаве");
		setNameRu("Без жидкости");
	}

	public boolean affects(FogType type) {
		return type == FogType.WATER && water.isEnabled() || type == FogType.LAVA && lava.isEnabled();
	}

	public void apply(FogData fog) {
		fog.environmentalStart = 0f;
		fog.environmentalEnd = distance.floatValue();
		fog.skyEnd = Math.max(fog.skyEnd, distance.floatValue());
		fog.cloudEnd = Math.max(fog.cloudEnd, distance.floatValue());
	}
}
