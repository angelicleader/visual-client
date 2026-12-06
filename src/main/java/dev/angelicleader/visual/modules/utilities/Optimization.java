package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.NumberSetting;

/** Caps the frame rate while the game window is not focused, to save power and keep the PC cool. */
public class Optimization extends Module {
	public final NumberSetting unfocusedFps = add(new NumberSetting("Unfocused FPS", 15, 1, 60, 1));

	public Optimization() {
		super("Optimization", "Lower FPS while the window is unfocused", Category.UTILITIES);
		setDescriptionRu("Снижает FPS, когда окно игры не активно");
		setNameRu("Оптимизация");
	}

	public int limit(int vanilla, boolean focused) {
		return focused ? vanilla : Math.min(vanilla, unfocusedFps.intValue());
	}
}
