package dev.angelicleader.visual.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Backdrop blur for HUD cards: one dual-Kawase blur of the frame per rendered frame, shared by every card.
 * <p>
 * While the GUI is extracted, {@link #request()} makes sure the half/quarter/eighth size targets exist (so the texture
 * view handed to the render states stays valid) and marks the frame. Right before the GUI draws (GuiRenderer#draw,
 * the world and hand are in the main target, the GUI is not), {@link #process()} copies the main target down and
 * back up through the Kawase passes; cards sample the half-size result in {@link VcPipelines#BLUR_RECT}. It uses
 * only the game's GpuDevice / RenderPass API, so it runs the same on Vulkan and OpenGL. Nothing is done in frames
 * without a blurred card.
 */
public final class HudBlur {
	private static final int LEVELS = 3;
	private static final TextureTarget[] targets = new TextureTarget[LEVELS];
	private static boolean requested;
	private static boolean failed;
	private static int processedFrames;

	private HudBlur() {
	}

	/** Called during extraction: returns the view cards should sample, or null when blur is unavailable. */
	public static @Nullable GpuTextureView request() {
		if (failed) {
			return null;
		}
		try {
			RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
			if (main == null || main.width <= 0 || main.height <= 0) {
				return null;
			}
			for (int i = 0; i < LEVELS; i++) {
				int w = Math.max(1, main.width >> (i + 1));
				int h = Math.max(1, main.height >> (i + 1));
				if (targets[i] == null) {
					targets[i] = new TextureTarget("Visual HUD blur " + i, w, h, GpuFormat.RGBA8_UNORM, null);
				} else if (targets[i].width != w || targets[i].height != h) {
					targets[i].resize(w, h);
				}
			}
			requested = true;
			return targets[0].getColorTextureView();
		} catch (RuntimeException e) {
			failed = true;
			dev.angelicleader.visual.VisualClient.LOGGER.warn("[Visual] HUD blur disabled", e);
			return null;
		}
	}

	/** Frames in which the blur passes ran (for the in-game test). */
	public static int processedFrames() {
		return processedFrames;
	}

	/** Runs the blur passes; called right before the GUI draws. */
	public static void process() {
		if (!requested) {
			return;
		}
		requested = false;
		RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		if (main == null || main.getColorTextureView() == null || targets[LEVELS - 1] == null) {
			return;
		}
		GpuTextureView src = main.getColorTextureView();
		for (int i = 0; i < LEVELS; i++) {
			pass(VcPipelines.KAWASE_DOWN, src, targets[i]);
			src = targets[i].getColorTextureView();
		}
		for (int i = LEVELS - 2; i >= 0; i--) {
			pass(VcPipelines.KAWASE_UP, targets[i + 1].getColorTextureView(), targets[i]);
		}
		processedFrames++;
	}

	private static void pass(RenderPipeline pipeline, GpuTextureView input, TextureTarget output) {
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
				() -> "Visual HUD blur", output.getColorTextureView(), Optional.empty(), null, OptionalDouble.empty())) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("InSampler", input, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			pass.draw(3, 1, 0, 0);
		}
	}

	public static com.mojang.renderpearl.api.textures.GpuSampler sampler() {
		return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
	}
}
