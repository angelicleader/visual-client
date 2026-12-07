package dev.angelicleader.visual.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * Liquid Glass rendering API on top of {@link VcPipelines#LIQUID_GLASS} and {@link HudBlur}.
 * <p>
 * All coordinates are in the current {@link GuiGraphicsExtractor#pose()} GUI units. Every call falls back
 * gracefully to a clean translucent frosted {@link Render2D} surface when backdrop blur is unavailable.
 */
public final class LiquidGlass {
	// Cool-neutral smoked crystal palette (minimalist translucent glass; adaptive shader preserves contrast over bright sky)
	private static final int SHELL_TINT = 0xFF131823;
	private static final float SHELL_BEVEL = 14f;
	private static final float SHELL_SPECULAR = 220f / 256f;

	private static final int PILL_NEUTRAL_TINT = 0xFF222A3A;
	private static final float PILL_BEVEL = 8f;
	private static final float PILL_SPECULAR = 150f / 256f;

	private static final int CARD_IDLE_TINT = 0xFF0E131D;
	private static final int CARD_HOVER_TINT = 0xFF212939;
	private static final int CARD_ACTIVE_TINT = 0xFF2B3548;
	private static final int CARD_ACTIVE_HOVER_TINT = 0xFF333F56;
	private static final float CARD_IDLE_SPECULAR = 70f / 256f;
	private static final float CARD_ACTIVE_SPECULAR = 118f / 256f;

	private static final int SPECULAR_WHITE = 0xFFF2F8FF;
	private static final int DIVIDER_COLOR = 0x20EAF2FF;

	private LiquidGlass() {
	}

	/**
	 * Renders a Liquid Glass rounded rectangle with refracted blurred backdrop, subtle edge chromatic dispersion,
	 * adaptive frosted readability, and directional Fresnel specular rim.
	 * <p>
	 * Falls back cleanly to a translucent frosted {@link Render2D#rect} with a whisper top sheen and hairline rim
	 * when {@link HudBlur} is unavailable.
	 *
	 * @return {@code true} if the live {@link VcPipelines#LIQUID_GLASS} shader was submitted, {@code false} if skipped or fallback was used
	 */
	public static boolean glass(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius,
			float bevel, float specular, int tintColor, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || h <= 0f || a <= 0.001f) {
			return false;
		}
		float hw = w * 0.5f;
		float hh = h * 0.5f;
		float r = LiquidGlassMath.clampRadius(radius, hw, hh);
		float b = LiquidGlassMath.clampBevel(bevel, hw, hh);
		float spec = LiquidGlassMath.clamp01(specular);

		float userOpacity = dev.angelicleader.visual.gui.Theme.glassOpacity();
		GpuTextureView view = HudBlur.request();
		if (view == null) {
			drawFallback(g, x, y, w, h, r, spec, tintColor, userOpacity, a);
			return false;
		}

		int vertexColor = LiquidGlassMath.packGlassVertexColor(tintColor, a);
		GlassRenderState state = GlassRenderState.create(
				TextureSetup.singleTexture(view, HudBlur.sampler()),
				new Matrix3x2f(g.pose()),
				x, y, w, h, r, b, spec, userOpacity, vertexColor, g.scissorStack.peek());
		if (state.bounds() != null) {
			g.guiRenderState.addGuiElement(state);
		}
		return true;
	}

	/**
	 * Liquid Glass HUD card: soft ambient drop shadow + refractive frosted glass tailored for compact HUD panels.
	 */
	public static void hudCard(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || h <= 0f || a <= 0.001f) {
			return;
		}
		float minDim = Math.min(w, h);
		float bevel = Math.min(10f, minDim * 0.35f);
		Render2D.shadow(g, x, y + 3f, w, h, radius, 12f, ColorUtil.multiplyAlpha(0x30000000, a));
		glass(g, x, y, w, h, radius, bevel, 200f / 256f, SHELL_TINT, a);
	}

	/**
	 * Main floating Liquid Glass window shell: airy two-layer soft drop shadow, refracted frosted glass body
	 * ({@code bevel = 14}, {@code specular = 220/256}), and crisp directional Fresnel rim.
	 */
	public static void shell(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || h <= 0f || a <= 0.001f) {
			return;
		}
		Render2D.shadow(g, x, y + 6f, w, h, radius, 26f, ColorUtil.multiplyAlpha(0x36000000, a));
		Render2D.shadow(g, x, y + 2f, w, h, radius, 10f, ColorUtil.multiplyAlpha(0x28000000, a));
		glass(g, x, y, w, h, radius, SHELL_BEVEL, SHELL_SPECULAR, SHELL_TINT, a);
	}

	/**
	 * Elevated translucent Liquid Glass pill for segmented control thumbs, active buttons, and floating controls
	 * ({@code bevel = 8}, {@code specular = 150/256}).
	 */
	public static void pill(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tintColor, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || h <= 0f || a <= 0.001f) {
			return;
		}
		Render2D.shadow(g, x, y + 1.5f, w, h, radius, 7f, ColorUtil.multiplyAlpha(0x2A000000, a));
		int tint = 0xFF000000 | LiquidGlassMath.resolveTintRgb(tintColor, PILL_NEUTRAL_TINT);
		glass(g, x, y, w, h, radius, PILL_BEVEL, PILL_SPECULAR, tint, a);
	}

	/**
	 * Calm translucent glass tile for module rows and list cards: subtly recessed when off ({@code specular = 70/256},
	 * flat frost) and gently lifted with crisp frosted specular edge when active or hovered.
	 */
	public static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius,
			boolean active, float hover, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || h <= 0f || a <= 0.001f) {
			return;
		}
		float hvr = LiquidGlassMath.clamp01(hover);
		float lift = active ? (0.75f + 0.25f * hvr) : (0.55f * hvr);
		if (lift > 0.04f) {
			Render2D.shadow(g, x, y + 1f, w, h, radius, 5f, ColorUtil.multiplyAlpha(0x1C000000, a * lift));
		}

		int tint = ColorUtil.lerp(active ? CARD_ACTIVE_TINT : CARD_IDLE_TINT,
				active ? CARD_ACTIVE_HOVER_TINT : CARD_HOVER_TINT, hvr);
		float bevel = active ? (3.5f + 1.5f * hvr) : (2.5f * hvr);
		float specular = (active ? CARD_ACTIVE_SPECULAR : CARD_IDLE_SPECULAR) + hvr * (active ? 0.055f : 0.10f);
		float cardAlpha = a * (active ? (0.78f + 0.08f * hvr) : (0.52f + 0.22f * hvr));

		glass(g, x, y, w, h, radius, bevel, specular, tint, cardAlpha);
	}

	/** 1px subtle frosted glass hairline divider. */
	public static void divider(GuiGraphicsExtractor g, float x, float y, float w, float alpha) {
		float a = LiquidGlassMath.clamp01(alpha);
		if (g == null || w <= 0f || a <= 0.001f) {
			return;
		}
		Render2D.rect(g, x, y, w, 1f, 0f, ColorUtil.multiplyAlpha(DIVIDER_COLOR, a));
	}

	private static void drawFallback(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius,
			float specular, int tintColor, float userOpacity, float alpha) {
		float fillAlpha = LiquidGlassMath.clamp(0.18f + userOpacity * 0.82f, 0.12f, 0.95f);
		int fill = ColorUtil.withAlpha(tintColor, Math.round(alpha * fillAlpha * 255f));
		Render2D.rect(g, x, y, w, h, radius, fill);

		int topSheen = ColorUtil.withAlpha(SPECULAR_WHITE, Math.round(alpha * (0.04f + 0.06f * specular) * 255f));
		int bottomSheen = ColorUtil.withAlpha(SPECULAR_WHITE, Math.round(alpha * (0.01f + 0.02f * specular) * 255f));
		Render2D.gradient(g, x, y, w, h, radius, topSheen, topSheen, bottomSheen, bottomSheen);

		int rim = ColorUtil.withAlpha(SPECULAR_WHITE, Math.round(alpha * (0.08f + 0.24f * specular) * 255f));
		Render2D.outline(g, x, y, w, h, radius, 1f, rim);
	}

	private record GlassRenderState(
			Matrix3x2fc pose,
			float x, float y, float w, float h,
			float radius, int packedBevel, int packedSpecular,
			int color,
			TextureSetup textureSetup,
			@Nullable ScreenRectangle scissorArea,
			@Nullable ScreenRectangle bounds
	) implements GuiElementRenderState {
		private static final float PAD = 1f;

		static GlassRenderState create(TextureSetup texture, Matrix3x2fc pose, float x, float y, float w, float h,
				float radius, float bevel, float specular, float userOpacity, int color, @Nullable ScreenRectangle scissor) {
			int bx0 = (int) Math.floor(x - PAD);
			int by0 = (int) Math.floor(y - PAD);
			int bx1 = (int) Math.ceil(x + w + PAD);
			int by1 = (int) Math.ceil(y + h + PAD);
			ScreenRectangle rect = new ScreenRectangle(bx0, by0, Math.max(1, bx1 - bx0), Math.max(1, by1 - by0))
					.transformMaxBounds(pose);
			ScreenRectangle bounds = scissor != null ? scissor.intersection(rect) : rect;
			return new GlassRenderState(
					pose, x, y, w, h, radius,
					LiquidGlassMath.packBevel(bevel),
					LiquidGlassMath.packSpecularAndOpacity(specular, userOpacity),
					color, texture, scissor, bounds);
		}

		@Override
		public RenderPipeline pipeline() {
			return VcPipelines.LIQUID_GLASS;
		}

		@Override
		public void buildVertices(VertexConsumer consumer) {
			float hw = w * 0.5f;
			float hh = h * 0.5f;
			float cx = x + hw;
			float cy = y + hh;
			float x0 = x - PAD;
			float y0 = y - PAD;
			float x1 = x + w + PAD;
			float y1 = y + h + PAD;
			vertex(consumer, x0, y0, cx, cy, hw, hh);
			vertex(consumer, x0, y1, cx, cy, hw, hh);
			vertex(consumer, x1, y1, cx, cy, hw, hh);
			vertex(consumer, x1, y0, cx, cy, hw, hh);
		}

		private void vertex(VertexConsumer c, float px, float py, float cx, float cy, float hw, float hh) {
			c.addVertexWith2DPose(pose, px, py)
					.setColor(color)
					.setUv(px - cx, py - cy)
					.setUv1(packedBevel, packedSpecular)
					.setUv3(hw, hh)
					.setLineWidth(radius);
		}
	}
}
