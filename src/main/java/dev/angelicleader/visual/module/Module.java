package dev.angelicleader.visual.module;

import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Base class of every feature. Only visual/HUD/utility features belong here: this client has no combat modules.
 */
public abstract class Module {
	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private final BindSetting bind;
	private boolean enabled;
	private String descriptionRu;
	private String nameRu;
	private BiConsumer<Module, Boolean> toggleListener = (m, e) -> { };

	protected Module(String name, String description, Category category) {
		this(name, description, category, BindSetting.NONE);
	}

	protected Module(String name, String description, Category category, int defaultKey) {
		this.name = Objects.requireNonNull(name);
		this.description = Objects.requireNonNull(description);
		this.category = Objects.requireNonNull(category);
		this.bind = new BindSetting("Bind", defaultKey);
	}

	protected <S extends Setting<?>> S add(S setting) {
		for (Setting<?> existing : settings) {
			if (existing.getName().equalsIgnoreCase(setting.getName())) {
				throw new IllegalArgumentException("Duplicate setting '" + setting.getName() + "' in " + name);
			}
		}
		settings.add(setting);
		return setting;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	/** Russian description for the ClickGUI (optional). */
	public String getDescriptionRu() {
		return descriptionRu;
	}

	protected void setDescriptionRu(String text) {
		this.descriptionRu = text;
	}

	/** Russian display name (the ClickGUI shows it when the interface language is Russian). */
	public String getNameRu() {
		return nameRu;
	}

	protected void setNameRu(String text) {
		this.nameRu = text;
	}

	/** True if the module name or a description contains the query (case-insensitive). */
	public boolean matches(String lowerQuery) {
		java.util.Locale l = java.util.Locale.ROOT;
		return name.toLowerCase(l).contains(lowerQuery) || description.toLowerCase(l).contains(lowerQuery)
				|| nameRu != null && nameRu.toLowerCase(l).contains(lowerQuery)
				|| descriptionRu != null && descriptionRu.toLowerCase(l).contains(lowerQuery);
	}

	public Category getCategory() {
		return category;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public Setting<?> getSetting(String settingName) {
		for (Setting<?> s : settings) {
			if (s.getName().equalsIgnoreCase(settingName)) {
				return s;
			}
		}
		return null;
	}

	public BindSetting getBind() {
		return bind;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
		toggleListener.accept(this, enabled);
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	/** Whether the module shows in ArrayList / toggle notifications. */
	public boolean isVisibleInArrayList() {
		return true;
	}

	void setToggleListener(BiConsumer<Module, Boolean> listener) {
		this.toggleListener = Objects.requireNonNull(listener);
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Called once per client tick while enabled. */
	public void onTick() {
	}

	@Override
	public String toString() {
		return name;
	}
}
