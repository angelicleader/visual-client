package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;

/** Stretches the world view to another aspect ratio (like a stretched resolution); GUI stays as is. */
public class AspectRatio extends Module {
	public final ModeSetting preset = add(new ModeSetting("Preset", "4:3", "4:3", "5:4", "16:10", "1:1", "Custom"));
	public final NumberSetting custom = add(new NumberSetting("Ratio", 1.33, 0.5, 3.0, 0.01).visibleWhen(() -> preset.is("Custom")));

	public AspectRatio() {
		super("Aspect Ratio", "Stretches the world view to another ratio", Category.VISUALS);
		setDescriptionRu("Растягивает картинку мира под другое соотношение сторон");
		setNameRu("Соотношение сторон");
	}

	public float ratio() {
		return switch (preset.get()) {
			case "4:3" -> 4f / 3f;
			case "5:4" -> 5f / 4f;
			case "16:10" -> 16f / 10f;
			case "1:1" -> 1f;
			default -> custom.floatValue();
		};
	}
}
