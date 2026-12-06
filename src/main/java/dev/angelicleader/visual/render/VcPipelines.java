package dev.angelicleader.visual.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.angelicleader.visual.VisualClient;
import net.minecraft.client.renderer.RenderPipelines;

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

	private VcPipelines() {
	}

	/** Forces class init so the pipelines are registered before the first resource reload compiles them. */
	public static void init() {
	}
}
