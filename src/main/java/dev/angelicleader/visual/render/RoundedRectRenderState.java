package dev.angelicleader.visual.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * One rounded rectangle for the GUI render state. Colours are per corner: top-left, top-right, bottom-right,
 * bottom-left (allows gradients). The quad is grown by the softness so shadows have room to fade out.
 */
public record RoundedRectRenderState(
		RenderPipeline pipeline,
		Matrix3x2fc pose,
		float x, float y, float w, float h,
		float radius, float softness, float outline,
		int colorTL, int colorTR, int colorBR, int colorBL,
		TextureSetup textureSetup,
		@Nullable ScreenRectangle scissorArea,
		@Nullable ScreenRectangle bounds
) implements GuiElementRenderState {

	public static RoundedRectRenderState create(Matrix3x2fc pose, float x, float y, float w, float h, float radius,
			float softness, float outline, int tl, int tr, int br, int bl, @Nullable ScreenRectangle scissor) {
		return create(VcPipelines.ROUNDED_RECT, TextureSetup.noTexture(), pose, x, y, w, h, radius, softness, outline, tl, tr, br, bl, scissor);
	}

	public static RoundedRectRenderState create(RenderPipeline pipeline, TextureSetup texture, Matrix3x2fc pose, float x, float y,
			float w, float h, float radius, float softness, float outline, int tl, int tr, int br, int bl, @Nullable ScreenRectangle scissor) {
		float pad = softness + 1f;
		int bx0 = (int) Math.floor(x - pad);
		int by0 = (int) Math.floor(y - pad);
		int bx1 = (int) Math.ceil(x + w + pad);
		int by1 = (int) Math.ceil(y + h + pad);
		ScreenRectangle b = new ScreenRectangle(bx0, by0, Math.max(1, bx1 - bx0), Math.max(1, by1 - by0)).transformMaxBounds(pose);
		ScreenRectangle bounds = scissor != null ? scissor.intersection(b) : b;
		return new RoundedRectRenderState(pipeline, pose, x, y, w, h, radius, softness, outline, tl, tr, br, bl, texture, scissor, bounds);
	}


	@Override
	public void buildVertices(VertexConsumer consumer) {
		float pad = softness + 1f;
		float hw = w / 2f;
		float hh = h / 2f;
		float cx = x + hw;
		float cy = y + hh;
		float x0 = x - pad;
		float y0 = y - pad;
		float x1 = x + w + pad;
		float y1 = y + h + pad;
		int soft = Math.min(32767, Math.round(softness * 16f));
		int line = Math.min(32767, Math.round(outline * 16f));
		vertex(consumer, x0, y0, cx, cy, hw, hh, soft, line, colorTL);
		vertex(consumer, x0, y1, cx, cy, hw, hh, soft, line, colorBL);
		vertex(consumer, x1, y1, cx, cy, hw, hh, soft, line, colorBR);
		vertex(consumer, x1, y0, cx, cy, hw, hh, soft, line, colorTR);
	}

	private void vertex(VertexConsumer c, float px, float py, float cx, float cy, float hw, float hh, int soft, int line, int color) {
		c.addVertexWith2DPose(pose, px, py)
				.setColor(color)
				.setUv(px - cx, py - cy)
				.setUv1(soft, line)
				.setUv3(hw, hh)
				.setLineWidth(radius);
	}
}
