package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.renderer.state.LightmapRenderState;

/** Raises the lightmap floor like night vision, so dark places are visible. Pure lightmap tweak, no effects added. */
public class FullBright extends Module {
	public final NumberSetting strength = add(new NumberSetting("Strength", 100, 10, 100, 5, "%"));

	public FullBright() {
		super("Full Bright", "Makes the world bright regardless of light level", Category.VISUALS);
		setDescriptionRu("Делает мир светлым независимо от освещения");
		setNameRu("Полная яркость");
	}

	public void apply(LightmapRenderState state) {
		state.nightVisionEffectIntensity = Math.max(state.nightVisionEffectIntensity, strength.floatValue() / 100f);
		state.brightness = Math.max(state.brightness, 1f);
		state.darknessEffectScale = 0f;
	}
}
