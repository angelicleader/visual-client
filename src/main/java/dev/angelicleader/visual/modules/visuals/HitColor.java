package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.mixin.visuals.OverlayTextureAccessor;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Recolours the red tint entities get when they are hurt (vanilla overlay texture, rows 0-7). */
public class HitColor extends Module {
	public static final int VANILLA = 0xB3FF0000;
	public final ModeSetting mode = add(new ModeSetting("Mode", "Static", "Static", "Accent", "Rainbow", "Pulse", "Gradient"));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF)
			.visibleWhen(() -> mode.is("Static") || mode.is("Pulse") || mode.is("Gradient")));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFFFF4D6D)
			.visibleWhen(() -> mode.is("Gradient")));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 70, 10, 100, 5, "%"));
	public final NumberSetting minOpacity = add(new NumberSetting("Min Opacity", 25, 0, 90, 5, "%")
			.visibleWhen(() -> mode.is("Pulse")));
	public final NumberSetting speed = add(new NumberSetting("Cycle Speed", 1.5, 0.2, 5.0, 0.1, "x")
			.visibleWhen(() -> mode.is("Rainbow") || mode.is("Pulse") || mode.is("Gradient")));
	public final NumberSetting saturation = add(new NumberSetting("Saturation", 85, 10, 100, 5, "%")
			.visibleWhen(() -> mode.is("Rainbow")));
	public final NumberSetting brightness = add(new NumberSetting("Brightness", 100, 20, 100, 5, "%")
			.visibleWhen(() -> mode.is("Rainbow")));
	public final BoolSetting brightFlash = add(new BoolSetting("Bright Flash", false));
	public final NumberSetting flashMix = add(new NumberSetting("Flash Mix", 30, 5, 80, 5, "%")
			.visibleWhen(brightFlash::isEnabled));

	private int applied = VANILLA;

	public HitColor() {
		super("Hit Color", "Colour of the hurt tint on entities", Category.VISUALS);
	}

	/** Pure timestamp-aware ARGB computation for the hurt overlay texture. */
	public int wantedAt(long nowMs, int accentArgb) {
		if (!isEnabled()) {
			return VANILLA;
		}
		float op = opacity.floatValue() / 100f;
		int baseRgb;
		switch (mode.get()) {
			case "Accent" -> baseRgb = accentArgb;
			case "Rainbow" -> {
				float hue = (float) ((nowMs * 0.00018 * speed.get()) % 1.0);
				baseRgb = SkyColor.hsbToRgb(hue, saturation.floatValue() / 100f, brightness.floatValue() / 100f);
			}
			case "Gradient" -> {
				float wave = (float) (0.5 - 0.5 * Math.cos(nowMs * 0.002 * speed.get()));
				baseRgb = ColorUtil.lerp(color.argb(), secondColor.argb(), wave);
			}
			case "Pulse" -> {
				float wave = (float) (0.5 - 0.5 * Math.cos(nowMs * 0.004 * speed.get()));
				float lo = Math.min(op, minOpacity.floatValue() / 100f);
				op = lo + (op - lo) * wave;
				baseRgb = color.argb();
			}
			default -> baseRgb = color.argb();
		}
		if (brightFlash.isEnabled()) {
			baseRgb = ColorUtil.lerp(baseRgb, 0xFFFFFFFF, flashMix.floatValue() / 100f);
		}
		int a = Math.max(0, Math.min(255, Math.round(op * 255f)));
		return a << 24 | baseRgb & 0xFFFFFF;
	}

	public int wanted() {
		int accent = VisualClient.get() != null ? Theme.accent() : color.argb();
		return wantedAt(System.currentTimeMillis(), accent);
	}

	@Override
	public void onTick() {
		sync();
	}

	@Override
	protected void onDisable() {
		sync();
	}

	/** Repaints the overlay texture if the wanted colour changed. Safe to call every tick. */
	public void sync() {
		int want = wanted();
		if (want == applied) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gameRenderer == null) {
			return;
		}
		OverlayTexture overlay = mc.gameRenderer.overlayTexture();
		DynamicTexture texture = ((OverlayTextureAccessor) overlay).visualclient$texture();
		NativeImage pixels = texture.getPixels();
		if (pixels == null) {
			return;
		}
		for (int y = 0; y < 8; y++) {
			for (int x = 0; x < 16; x++) {
				pixels.setPixel(x, y, want);
			}
		}
		texture.upload();
		applied = want;
	}
}
