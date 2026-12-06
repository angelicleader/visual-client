package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import dev.angelicleader.visual.mixin.visuals.OverlayTextureAccessor;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Recolours the red tint entities get when they are hurt (vanilla overlay texture, rows 0-7). */
public class HitColor extends Module {
	public static final int VANILLA = 0xB3FF0000;
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 70, 10, 100, 5, "%"));

	private int applied = VANILLA;

	public HitColor() {
		super("Hit Color", "Colour of the hurt tint on entities", Category.VISUALS);
		setDescriptionRu("Цвет подсветки сущностей при ударе");
		setNameRu("Цвет удара");
	}

	public int wanted() {
		if (!isEnabled()) {
			return VANILLA;
		}
		int a = Math.round(opacity.floatValue() / 100f * 255f);
		return a << 24 | color.argb() & 0xFFFFFF;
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
		if (mc.gameRenderer == null) {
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
