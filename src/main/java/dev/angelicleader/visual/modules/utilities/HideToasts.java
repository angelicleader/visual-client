package dev.angelicleader.visual.modules.utilities;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;

/** Hides pop-up toasts in the top right corner by category and optionally scales remaining toast display duration. */
public class HideToasts extends Module {
	public final BoolSetting hideAll = add(new BoolSetting("Hide All Toasts", false));
	public final BoolSetting advancements = add(new BoolSetting("Advancements", true)
			.visibleWhen(() -> !hideAll.isEnabled()));
	public final BoolSetting recipes = add(new BoolSetting("Recipes", true)
			.visibleWhen(() -> !hideAll.isEnabled()));
	public final BoolSetting tutorial = add(new BoolSetting("Tutorial", true)
			.visibleWhen(() -> !hideAll.isEnabled()));
	public final BoolSetting system = add(new BoolSetting("System", false)
			.visibleWhen(() -> !hideAll.isEnabled()));
	public final BoolSetting nowPlaying = add(new BoolSetting("Music Now Playing", false)
			.visibleWhen(() -> !hideAll.isEnabled()));
	public final BoolSetting unsecureServer = add(new BoolSetting("Unsecure Chat Warning", true)
			.visibleWhen(() -> !hideAll.isEnabled() && !system.isEnabled()));
	public final BoolSetting narrator = add(new BoolSetting("Narrator Notice", true)
			.visibleWhen(() -> !hideAll.isEnabled() && !system.isEnabled()));
	public final BoolSetting periodicNotices = add(new BoolSetting("Periodic / Backup", false)
			.visibleWhen(() -> !hideAll.isEnabled() && !system.isEnabled()));
	public final NumberSetting durationScale = add(new NumberSetting("Duration Scale", 100, 25, 200, 5, "%")
			.visibleWhen(() -> !hideAll.isEnabled()));

	public HideToasts() {
		super("Hide Toasts", "Hides advancement, recipe and tutorial pop-ups", Category.UTILITIES);
	}

	public boolean hidesNowPlaying() {
		return hideAll.isEnabled() || nowPlaying.isEnabled();
	}

	public double durationMultiplier() {
		return durationScale.get() / 100.0;
	}

	public boolean hides(Toast toast) {
		if (hideAll.isEnabled()) {
			return true;
		}
		if (toast instanceof AdvancementToast) {
			return advancements.isEnabled();
		}
		if (toast instanceof RecipeToast) {
			return recipes.isEnabled();
		}
		if (toast instanceof TutorialToast) {
			return tutorial.isEnabled();
		}
		if (toast instanceof NowPlayingToast) {
			return nowPlaying.isEnabled();
		}
		if (toast instanceof SystemToast st) {
			if (system.isEnabled()) {
				return true;
			}
			SystemToast.SystemToastId token = st.getToken();
			if (unsecureServer.isEnabled() && token == SystemToast.SystemToastId.UNSECURE_SERVER_WARNING) {
				return true;
			}
			if (narrator.isEnabled() && token == SystemToast.SystemToastId.NARRATOR_TOGGLE) {
				return true;
			}
			if (periodicNotices.isEnabled() && (token == SystemToast.SystemToastId.PERIODIC_NOTIFICATION
					|| token == SystemToast.SystemToastId.WORLD_BACKUP)) {
				return true;
			}
		}
		return false;
	}
}
