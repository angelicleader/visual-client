package dev.angelicleader.visual.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.angelicleader.visual.VisualClient;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Custom GUI pipelines. They go through Mojang's RenderPipeline / GpuDevice abstraction, so the same pipeline is
 * compiled by ShaderC for whichever backend the game started with (Vulkan or OpenGL).
 */
public final class VcPipelines {
	/** Position, colour, local position, (softness, outline) packed as shorts, half size, radius. */
	public static final VertexFormat ROUNDED_RECT_FORMAT = VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("UV1", GpuFormat.RG16_SINT)
			.addAttribute("UV3", GpuFormat.RG32_FLOAT)
			.addAttribute("LineWidth", GpuFormat.R32_FLOAT)
			.build();

	public static final RenderPipeline ROUNDED_RECT = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
					.withLocation(VisualClient.id("pipeline/rounded_rect"))
					.withVertexShader(VisualClient.id("core/rounded_rect"))
					.withFragmentShader(VisualClient.id("core/rounded_rect"))
					.withVertexBinding(0, ROUNDED_RECT_FORMAT)
					.build());

	/** Rounded rect filled with the blurred frame (Sampler0 = HUD blur texture, sampled at the fragment's screen position). */
	public static final RenderPipeline BLUR_RECT = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
					.withLocation(VisualClient.id("pipeline/blur_rect"))
					.withVertexShader(VisualClient.id("core/blur_rect"))
					.withFragmentShader(VisualClient.id("core/blur_rect"))
					.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
					.withVertexBinding(0, ROUNDED_RECT_FORMAT)
					.build());

	/** Liquid Glass rounded rect (Sampler0 = HUD blur texture, analytic bevel refraction + Fresnel specular rim). */
	public static final RenderPipeline LIQUID_GLASS = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
					.withLocation(VisualClient.id("pipeline/liquid_glass"))
					.withVertexShader(VisualClient.id("core/liquid_glass"))
					.withFragmentShader(VisualClient.id("core/liquid_glass"))
					.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
					.withVertexBinding(0, ROUNDED_RECT_FORMAT)
					.build());

	/** Dual-Kawase down / up sampling and sharp copy passes (fullscreen triangle, InSampler = previous level). */
	public static final RenderPipeline KAWASE_COPY = fullscreen("kawase_copy");
	public static final RenderPipeline KAWASE_DOWN = fullscreen("kawase_down");
	public static final RenderPipeline KAWASE_UP = fullscreen("kawase_up");

	private static RenderPipeline fullscreen(String name) {
		return RenderPipelines.register(
				RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
						.withLocation(VisualClient.id("pipeline/" + name))
						.withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
						.withFragmentShader(VisualClient.id("core/" + name))
						.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
						.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
						.withColorTargetState(ColorTargetState.DEFAULT)
						.build());
	}

	private VcPipelines() {
	}

	/** Forces class init so the pipelines are registered before the first resource reload compiles them. */
	public static void init() {
	}
}
