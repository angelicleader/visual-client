package dev.angelicleader.visual.gui;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.modules.client.ClientSettings;
import dev.angelicleader.visual.util.ColorUtil;

/**
 * Palette measured from the reference video (06:26-07:50, analysed at 2 fps): dark acrylic graphite windows,
 * near-transparent idle cards, violet accent, muted grey inactive text.
 */
public final class Theme {
	public static final int WINDOW = 0xE6121118;      // rgba(18,17,24,0.90)
	public static final int BG = 0xFF10111A;
	public static final int BG_2 = 0xFF161722;
	public static final int POPUP = 0xF51A1926;
	public static final int INSET = 0xFF12111A;
	public static final int HUD = 0xD115141F;         // rgba(21,20,31,0.82)
	public static final int HUD_SUB = 0xBF15141F;     // rgba(21,20,31,0.75)
	public static final int CARD_IDLE = 0x05FFFFFF;
	public static final int CARD_ON = 0x0FFFFFFF;
	public static final int CARD = 0xFF1C1D2D;
	public static final int CARD_HOVER = 0xFF232538;
	public static final int BORDER = 0x12FFFFFF;
	public static final int BORDER_HUD = 0x14FFFFFF;
	public static final int SHADOW = 0x66000000;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_ON = 0xFFEDEDF0;
	public static final int TEXT_OFF = 0xFFA2A1AC;
	public static final int TEXT_2 = 0xFF8F93A9;
	public static final int TAB_IDLE = 0xFF7A7A85;
	public static final int ICON = 0xFF8E8D99;
	public static final int DOTS = 0xFF6E6D78;
	public static final int TEXT_3 = 0xFF5D6175;
	public static final int TOGGLE_OFF = 0xFF2A2833;
	public static final int KNOB_OFF = 0xFF6E6D78;
	public static final int TRACK = 0xFF2A2C3F;
	public static final int DANGER = 0xFFFF4D6D;
	public static final int SUCCESS = 0xFF71D6B2;
	public static final int SPARK = 0xFFFF8A5C;
	public static final int ONLINE = 0xFF3DDC84;
	public static final float RADIUS_CARD = 10f;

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
		return ColorUtil.lerp(accent(), 0xFFFFFFFF, 0.25f);
	}

	public static int window() {
		ClientSettings cs = settings();
		int a = (int) (cs.panelOpacity.get() * 2.55);
		if (!cs.menuBlur.isEnabled()) {
			a = Math.max(a, 0xF0);
		}
		return ColorUtil.withAlpha(WINDOW, a);
	}

	public static int panel() {
		return window();
	}

	public static int hudPanel() {
		return HUD;
	}

	public static float uiScale() {
		return settings().uiScale.floatValue();
	}

	/** Text colour for client branding: "Client Color" when enabled, white otherwise. */
	public static int brand() {
		ClientSettings cs = settings();
		return cs.clientColorOn.isEnabled() ? cs.clientColor.argb() | 0xFF000000 : TEXT;
	}
}
