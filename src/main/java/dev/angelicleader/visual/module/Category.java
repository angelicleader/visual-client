package dev.angelicleader.visual.module;

/** Tabs of the ClickGUI, left to right (matches the reference video: Visuals / HUD / Utilities). */
public enum Category {
	VISUALS("Visuals"),
	HUD("HUD"),
	UTILITIES("Utilities");

	private final String displayName;

	Category(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}
}
