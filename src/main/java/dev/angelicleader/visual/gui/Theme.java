package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.util.ColorUtil;

/**
 * Palette measured from the reference video (06:26-07:50, analysed at 2 fps): dark acrylic graphite windows,
 * near-transparent idle cards, violet accent, muted grey inactive text.
 */
public final class Theme {
	// ClickGUI (measured on the 1080p trailer frame 06:28 and the general settings frame 06:56)
	public static final int WINDOW = 0xF5111117;      // #111117
	public static final int POPUP = 0xFA1A1920;       // #1A1920
	public static final int INSET = 0xFF14131A;       // dropdown / search field
	public static final int DOCK = 0xFA1B1D1F;        // #1B1D1F
	public static final int CARD_IDLE = 0x04FFFFFF;   // #131219 over #111117 (spec pipette)
	public static final int CARD_ON = 0x0AFFFFFF;     // #1A1920 over #111117 (spec pipette)
	public static final int SEPARATOR = 0x12FFFFFF;
	// HUD cards: dark tint over the blurred frame (alpha measured over grass / sky), more opaque without blur
	public static final int HUD = 0xE6121118;     // dark like the ClickGUI window (#111117 - #1A1920) even over bright sky
	public static final int HUD_SOLID = 0xF5121118;
	public static final int HUD_SUB = 0xD21C1D23;
	public static final int BG = 0xFF10111A;
	public static final int BG_2 = 0xFF161722;
	public static final int CARD = 0xFF1C1D2D;
	public static final int CARD_HOVER = 0xFF232538;
	public static final int BORDER = 0x12FFFFFF;
	public static final int BORDER_HUD = 0x10FFFFFF;
	public static final int SHADOW = 0x55000000;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_ON = 0xFFF2F2F5;
	public static final int TEXT_OFF = 0xFF5C5C66;
	public static final int TEXT_2 = 0xFF8D8D99;
	public static final int TAB_IDLE = 0xFF5E5E69;
	public static final int ICON = 0xFF6E6E78;
	public static final int DOTS = 0xFF6E6E78;
	public static final int TEXT_3 = 0xFF55555F;
	public static final int TOGGLE_OFF = 0xFF2A2931;
	public static final int KNOB_OFF = 0xFF4A4954;
	public static final int TRACK = 0xFF2A2A33;
	public static final int DANGER = 0xFFFF4D5E;
	public static final int SUCCESS = 0xFF5BD08A;
	public static final int SPARK = 0xFFFF7A45;
	public static final int ONLINE = 0xFF3DDC84;
	public static final float RADIUS_CARD = 8f;

	private Theme() {
	}

	private static ClientSettings settings() {
		return VisualClient.get().modules().get(ClientSettings.class);
	}

	public static int accent() {
		return settings().accent.argb() | 0xFF000000;
	}

	/** Lighter accent (#8E7DFF for the default) for HP text and gradient ends. */
	public static int accent2() {
		return ColorUtil.lerp(accent(), 0xFFFFFFFF, 0.18f);
	}

	public static int window() {
		ClientSettings cs = settings();
		int a = (int) (cs.panelOpacity.get() * 2.55);
		if (!cs.menuBlur.isEnabled()) {
			a = Math.max(a, 0xF8);
		}
		return ColorUtil.withAlpha(WINDOW, a);
	}

	public static int panel() {
		return window();
	}

	public static int hudPanel() {
		return hudBlur() ? HUD : HUD_SOLID;
	}

	public static boolean hudBlur() {
		return settings().hudBlur.isEnabled();
	}

	public static float uiScale() {
		return settings().uiScale.floatValue();
	}

	/** "Client Color": colour of client elements and visual effects (trails, hats...). */
	public static int brand() {
		ClientSettings cs = settings();
		return cs.clientColor.argb() | 0xFF000000;
	}

	public static boolean liquidGlass() {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return false;
		}
		ClientSettings cs = vc.modules().get(ClientSettings.class);
		return cs != null && cs.liquidGlassGui.isEnabled();
	}

	public static boolean liquidGlassHud() {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return false;
		}
		ClientSettings cs = vc.modules().get(ClientSettings.class);
		return cs != null && cs.liquidGlassGui.isEnabled() && cs.liquidGlassHud.isEnabled();
	}

	public static float glassOpacity() {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return 0.32f;
		}
		ClientSettings cs = vc.modules().get(ClientSettings.class);
		return cs != null ? cs.glassOpacity.floatValue() / 100f : 0.32f;
	}

	public static float glassBlur() {
		VisualClient vc = VisualClient.get();
		if (vc == null) {
			return 0.75f;
		}
		ClientSettings cs = vc.modules().get(ClientSettings.class);
		return cs != null ? cs.glassBlur.floatValue() / 100f : 0.75f;
	}
}
