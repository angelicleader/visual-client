package dev.angelicleader.visual.render;

import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;

/** Shape helpers on top of the rounded-rect shader. All coordinates are GUI units and may be fractional. */
public final class Render2D {
	private Render2D() {
	}

	public static void rect(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int color) {
		gradient(g, x, y, w, h, radius, color, color, color, color);
	}

	/** Corner colours: top-left, top-right, bottom-right, bottom-left. */
	public static void gradient(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius,
			int tl, int tr, int br, int bl) {
		if (w <= 0 || h <= 0 || (ColorUtil.alpha(tl) | ColorUtil.alpha(tr) | ColorUtil.alpha(br) | ColorUtil.alpha(bl)) == 0) {
			return;
		}
		submit(g, RoundedRectRenderState.create(new Matrix3x2f(g.pose()), x, y, w, h, radius, 0, 0, tl, tr, br, bl,
				g.scissorStack.peek()));
	}

	public static void horizontalGradient(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int left, int right) {
		gradient(g, x, y, w, h, radius, left, right, right, left);
	}

	public static void outline(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float thickness, int color) {
		if (w <= 0 || h <= 0 || ColorUtil.alpha(color) == 0) {
			return;
		}
		submit(g, RoundedRectRenderState.create(new Matrix3x2f(g.pose()), x, y, w, h, radius, 0, thickness,
				color, color, color, color, g.scissorStack.peek()));
	}

	/** Soft drop shadow / glow around a rounded rect. */
	public static void shadow(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float blur, int color) {
		if (w <= 0 || h <= 0 || ColorUtil.alpha(color) == 0 || blur <= 0) {
			return;
		}
		submit(g, RoundedRectRenderState.create(new Matrix3x2f(g.pose()), x, y, w, h, radius, blur, 0,
				color, color, color, color, g.scissorStack.peek()));
	}

	public static void circle(GuiGraphicsExtractor g, float cx, float cy, float r, int color) {
		rect(g, cx - r, cy - r, r * 2, r * 2, r, color);
	}

	/**
	 * Backdrop blur under a HUD card: the blurred frame clipped to the rounded rect, tinted by {@code tint} (rgb
	 * multiply, alpha = fade). Returns false when blur is unavailable so the caller can use a more opaque fill.
	 */
	public static boolean blur(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tint) {
		if (w <= 0 || h <= 0 || ColorUtil.alpha(tint) == 0) {
			return false;
		}
		com.mojang.renderpearl.api.textures.GpuTextureView view = HudBlur.request();
		if (view == null) {
			return false;
		}
		submit(g, RoundedRectRenderState.create(VcPipelines.BLUR_RECT,
				net.minecraft.client.gui.render.TextureSetup.singleTexture(view, HudBlur.sampler()),
				new Matrix3x2f(g.pose()), x, y, w, h, radius, 0, 0, tint, tint, tint, tint, g.scissorStack.peek()));
		return true;
	}

	/** Panel in the client style: shadow, fill and a hairline border. */
	public static void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius,
			int fill, int border, int shadow, float alpha) {
		shadow(g, x, y + 2, w, h, radius, 10, ColorUtil.multiplyAlpha(shadow, alpha));
		rect(g, x, y, w, h, radius, ColorUtil.multiplyAlpha(fill, alpha));
		outline(g, x, y, w, h, radius, 1f, ColorUtil.multiplyAlpha(border, alpha));
	}

	private static void submit(GuiGraphicsExtractor g, RoundedRectRenderState state) {
		if (state.bounds() != null) {
			g.guiRenderState.addGuiElement(state);
		}
	}
}
