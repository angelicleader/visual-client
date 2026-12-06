package dev.angelicleader.visual.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

public class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private final List<BiConsumer<Module, Boolean>> toggleListeners = new ArrayList<>();

	public <M extends Module> M register(M module) {
		if (get(module.getName()) != null) {
			throw new IllegalArgumentException("Duplicate module name: " + module.getName());
		}
		module.setToggleListener(this::fireToggle);
		modules.add(module);
		return module;
	}

	private void fireToggle(Module module, Boolean enabled) {
		for (BiConsumer<Module, Boolean> listener : toggleListeners) {
			listener.accept(module, enabled);
		}
	}

	public void addToggleListener(BiConsumer<Module, Boolean> listener) {
		toggleListeners.add(listener);
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public List<Module> byCategory(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.getCategory() == category) {
				out.add(m);
			}
		}
		out.sort(Comparator.comparing(m -> m.getName().toLowerCase(Locale.ROOT)));
		return out;
	}

	public List<Module> search(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (q.isEmpty() || m.matches(q)) {
				out.add(m);
			}
		}
		out.sort(Comparator.comparing(m -> m.getName().toLowerCase(Locale.ROOT)));
		return out;
	}

	public Module get(String name) {
		for (Module m : modules) {
			if (m.getName().equalsIgnoreCase(name)) {
				return m;
			}
		}
		return null;
	}

	public <M extends Module> M get(Class<M> type) {
		for (Module m : modules) {
			if (type.isInstance(m)) {
				return type.cast(m);
			}
		}
		return null;
	}

	public List<Module> getEnabled() {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.isEnabled()) {
				out.add(m);
			}
		}
		return out;
	}

	/** Toggles every module bound to this key. Returns how many were toggled. */
	public int onKeyPressed(int keyCode) {
		int toggled = 0;
		for (Module m : modules) {
			if (m.getBind().matches(keyCode)) {
				m.toggle();
				toggled++;
			}
		}
		return toggled;
	}

	public void tick() {
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.onTick();
			}
		}
	}
}
