package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;

/** Hides the pop-up toasts in the top right corner, by kind. */
public class HideToasts extends Module {
	public final BoolSetting advancements = add(new BoolSetting("Advancements", true));
	public final BoolSetting recipes = add(new BoolSetting("Recipes", true));
	public final BoolSetting tutorial = add(new BoolSetting("Tutorial", true));
	public final BoolSetting system = add(new BoolSetting("System", false));

	public HideToasts() {
		super("Hide Toasts", "Hides advancement, recipe and tutorial pop-ups", Category.UTILITIES);
		setDescriptionRu("Скрывает всплывающие уведомления достижений, рецептов и подсказок");
		setNameRu("Скрыть тосты");
	}

	public boolean hides(Toast toast) {
		return toast instanceof AdvancementToast && advancements.isEnabled()
				|| toast instanceof RecipeToast && recipes.isEnabled()
				|| toast instanceof TutorialToast && tutorial.isEnabled()
				|| toast instanceof SystemToast && system.isEnabled();
	}
}
