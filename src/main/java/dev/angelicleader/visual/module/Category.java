package dev.angelicleader.visual.module;

/** Tabs of the ClickGUI, left to right (matches the reference video: Visuals / HUD / Utilities). */
public enum Category {
	VISUALS("Visuals", "Визуалы"),
	HUD("HUD", "HUD"),
	UTILITIES("Utilities", "Утилиты");

	private final String displayName;
	private final String displayNameRu;

	Category(String displayName, String displayNameRu) {
		this.displayName = displayName;
		this.displayNameRu = displayNameRu;
	}

	public String displayNameRu() {
		return displayNameRu;
	}

	public String displayName() {
		return displayName;
	}
}
