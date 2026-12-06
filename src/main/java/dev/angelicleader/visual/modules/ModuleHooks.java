package dev.angelicleader.visual.modules;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Module;
import org.jspecify.annotations.Nullable;

/** Null-safe access to modules from mixins: returns the module only while it is enabled. */
public final class ModuleHooks {
	private ModuleHooks() {
	}

	public static <M extends Module> @Nullable M active(Class<M> type) {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return null;
		}
		M m = vc.modules().get(type);
		return m != null && m.isEnabled() ? m : null;
	}
}
