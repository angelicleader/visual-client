package dev.angelicleader.visual;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.backend.api.SpvModule;
import com.mojang.renderpearl.frontend.shaders.SPIRVModule;
import dev.angelicleader.visual.render.LiquidGlassMath;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.Shaderc;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiquidGlassTest {
	private static final int SPIRV_MAGIC = 0x07230203;

	@Test
	void shadersCompileWithShaderCForBothVulkanAndOpenGlAndMatchBlurRectInterface() throws Exception {
		String glassVsh = readShader("assets/visualclient/shaders/core/liquid_glass.vsh");
		String glassFsh = readShader("assets/visualclient/shaders/core/liquid_glass.fsh");
		String blurVsh = readShader("assets/visualclient/shaders/core/blur_rect.vsh");
		String blurFsh = readShader("assets/visualclient/shaders/core/blur_rect.fsh");

		// Match RenderPearl GlslCompiler flags for Vulkan (zero-to-one) and OpenGL (-1..1),
		// plus explicit OpenGL 4.5 SPIR-V target validation.
		int[][] targets = {
				{Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_2, 1},
				{Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_2, 0},
				{Shaderc.shaderc_target_env_opengl, Shaderc.shaderc_env_version_opengl_4_5, 0}
		};

		for (int[] target : targets) {
			boolean zeroToOne = target[2] != 0;
			try (SPIRVModule gv = compileWithShaderC("visualclient:core/liquid_glass.vsh", glassVsh, ShaderType.VERTEX, target[0], target[1], zeroToOne);
					SPIRVModule gf = compileWithShaderC("visualclient:core/liquid_glass.fsh", glassFsh, ShaderType.FRAGMENT, target[0], target[1], zeroToOne);
					SPIRVModule bv = compileWithShaderC("visualclient:core/blur_rect.vsh", blurVsh, ShaderType.VERTEX, target[0], target[1], zeroToOne);
					SPIRVModule bf = compileWithShaderC("visualclient:core/blur_rect.fsh", blurFsh, ShaderType.FRAGMENT, target[0], target[1], zeroToOne)) {

				assertValidSpirv(gv.spv());
				assertValidSpirv(gf.spv());

				SpvModule.Reflection gvRef = gv.reflect();
				SpvModule.Reflection gfRef = gf.reflect();
				SpvModule.Reflection bvRef = bv.reflect();
				SpvModule.Reflection bfRef = bf.reflect();

				// Exact vertex attribute interface parity with ROUNDED_RECT_FORMAT / blur_rect.vsh
				assertEquals(locations(bvRef.inputs()), locations(gvRef.inputs()));
				assertEquals(names(bvRef.inputs()), names(gvRef.inputs()));
				assertEquals(locations(bvRef.outputs()), locations(gvRef.outputs()));
				assertEquals(descriptorNames(bvRef), descriptorNames(gvRef));

				// Exact fragment interface & descriptor parity with blur_rect.fsh
				assertEquals(locations(bfRef.inputs()), locations(gfRef.inputs()));
				assertEquals(locations(bfRef.outputs()), locations(gfRef.outputs()));
				assertEquals(descriptorNames(bfRef), descriptorNames(gfRef));
				assertTrue(descriptorNames(gfRef).contains("Sampler0"));
				assertTrue(descriptorNames(gfRef).contains("DynamicTransforms"));
				assertTrue(descriptorNames(gvRef).contains("Projection"));
			}
			String copyFsh = readShader("assets/visualclient/shaders/core/kawase_copy.fsh");
			try (SPIRVModule cf = compileWithShaderC("visualclient:core/kawase_copy.fsh", copyFsh, ShaderType.FRAGMENT, target[0], target[1], zeroToOne)) {
				assertValidSpirv(cf.spv());
				assertTrue(descriptorNames(cf.reflect()).contains("InSampler"));
			}
		}
	}

	@Test
	void parameterPackingMatchesShaderEncoding() {
		// UV1.x: bevel * 16
		assertEquals(224, LiquidGlassMath.packBevel(14f));
		assertEquals(14f, LiquidGlassMath.unpackBevel(224), 1e-6f);
		assertEquals(128, LiquidGlassMath.packBevel(8f));
		assertEquals(0, LiquidGlassMath.packBevel(0f));
		assertEquals(0, LiquidGlassMath.packBevel(-5f));
		assertEquals(0, LiquidGlassMath.packBevel(Float.NaN));
		assertEquals(LiquidGlassMath.MAX_BEVEL_PACKED, LiquidGlassMath.packBevel(99999f));

		// UV1.y: highlight/glass strength * 256, clamped 0..255
		assertEquals(220, LiquidGlassMath.packSpecular(220f / 256f));
		assertEquals(150, LiquidGlassMath.packSpecular(150f / 256f));
		assertEquals(70, LiquidGlassMath.packSpecular(70f / 256f));
		assertEquals(0, LiquidGlassMath.packSpecular(0f));
		assertEquals(0, LiquidGlassMath.packSpecular(-0.2f));
		assertEquals(0, LiquidGlassMath.packSpecular(Float.NaN));
		assertEquals(255, LiquidGlassMath.packSpecular(1f));
		assertEquals(255, LiquidGlassMath.packSpecular(1.5f));
		assertEquals(220f / 256f, LiquidGlassMath.unpackSpecular(220), 1e-6f);

		// UV1.y combined specular + user opacity encoding and blur levels
		int packed0 = LiquidGlassMath.packSpecularAndOpacity(220f / 256f, 0f);
		assertEquals(220f / 256f, LiquidGlassMath.unpackSpecular(packed0), 1e-6f);
		assertEquals(0f, LiquidGlassMath.unpackOpacity(packed0), 1e-6f);
		int packed32 = LiquidGlassMath.packSpecularAndOpacity(150f / 256f, 0.32f);
		assertEquals(150f / 256f, LiquidGlassMath.unpackSpecular(packed32), 1e-6f);
		assertEquals(0.32f, LiquidGlassMath.unpackOpacity(packed32), 1e-6f);
		assertEquals(-1f, LiquidGlassMath.unpackOpacity(220), 1e-6f);
		assertEquals(0f, LiquidGlassMath.resolveTintOpacity(0.95f, 0.09f, 0f), 1e-6f);
		assertTrue(LiquidGlassMath.resolveTintOpacity(0.50f, 0.09f, 0.80f) >= 0.80f);
		assertEquals(0, LiquidGlassMath.blurLevels(0f));
		assertEquals(1, LiquidGlassMath.blurLevels(0.25f));
		assertEquals(2, LiquidGlassMath.blurLevels(0.50f));
		assertEquals(3, LiquidGlassMath.blurLevels(0.75f));
		assertEquals(4, LiquidGlassMath.blurLevels(1.0f));

		// Vertex color packs tint RGB with overall fade alpha
		assertEquals(0xFF131823, LiquidGlassMath.packGlassVertexColor(0x00131823, 1f));
		assertEquals(0x80131823, LiquidGlassMath.packGlassVertexColor(0xFF131823, 0.5f));
		assertEquals(0x00131823, LiquidGlassMath.packGlassVertexColor(0xFF131823, 0f));

		// Pill tint resolution handles empty, opaque, bare RGB, and partial-alpha tints
		assertEquals(0x222A3A, LiquidGlassMath.resolveTintRgb(0, 0xFF222A3A));
		assertEquals(0x7B61FF, LiquidGlassMath.resolveTintRgb(0xFF7B61FF, 0xFF222A3A));
		assertEquals(0x7B61FF, LiquidGlassMath.resolveTintRgb(0x007B61FF, 0xFF222A3A));
		int blended = LiquidGlassMath.resolveTintRgb(0x80FFFFFF, 0xFF000000);
		assertEquals(0x80, (blended >> 16) & 0xFF);
		assertEquals(0x80, (blended >> 8) & 0xFF);
		assertEquals(0x80, blended & 0xFF);
	}

	@Test
	void roundedBoxSdfAndAnalyticNormalAreExactUnitAndContinuous() {
		float bx = 100f;
		float by = 60f;
		float r = 12f;

		// SDF values on edges, center, and rounded corner arc
		assertEquals(-60f, LiquidGlassMath.roundedBoxSdf(0f, 0f, bx, by, r), 1e-4f);
		assertEquals(0f, LiquidGlassMath.roundedBoxSdf(0f, -by, bx, by, r), 1e-4f);
		assertEquals(0f, LiquidGlassMath.roundedBoxSdf(bx, 0f, bx, by, r), 1e-4f);
		float cornerCoord = (float) (r / Math.sqrt(2.0));
		assertEquals(0f, LiquidGlassMath.roundedBoxSdf(bx - r + cornerCoord, by - r + cornerCoord, bx, by, r), 1e-4f);

		// Exact cardinal & 45-degree corner outward normals
		assertNormal(0f, -1f, LiquidGlassMath.roundedBoxNormal(0f, -by, bx, by, r));
		assertNormal(0f, 1f, LiquidGlassMath.roundedBoxNormal(0f, by, bx, by, r));
		assertNormal(-1f, 0f, LiquidGlassMath.roundedBoxNormal(-bx, 0f, bx, by, r));
		assertNormal(1f, 0f, LiquidGlassMath.roundedBoxNormal(bx, 0f, bx, by, r));
		float invSqrt2 = (float) (1.0 / Math.sqrt(2.0));
		assertNormal(-invSqrt2, -invSqrt2, LiquidGlassMath.roundedBoxNormal(-(bx - r + 5f), -(by - r + 5f), bx, by, r));
		assertNormal(invSqrt2, invSqrt2, LiquidGlassMath.roundedBoxNormal(bx - r + 5f, by - r + 5f, bx, by, r));

		// Continuous across the dist = -r boundary and across the interior 45-deg diagonal (bevel > radius)
		float[] justOutside = LiquidGlassMath.roundedBoxNormal(bx - r + 0.01f, by - r + 0.01f, bx, by, r);
		float[] justInside = LiquidGlassMath.roundedBoxNormal(bx - r - 0.01f, by - r - 0.01f, bx, by, r);
		assertEquals(justOutside[0], justInside[0], 1e-3f);
		assertEquals(justOutside[1], justInside[1], 1e-3f);

		float[] diagMid = LiquidGlassMath.roundedBoxNormal(bx - r - 2f, by - r - 2f, bx, by, r);
		assertNormal(invSqrt2, invSqrt2, diagMid);
		float[] diagA = LiquidGlassMath.roundedBoxNormal(bx - r - 2f, by - r - 2.02f, bx, by, r);
		float[] diagB = LiquidGlassMath.roundedBoxNormal(bx - r - 2.02f, by - r - 2f, bx, by, r);
		assertTrue(diagA[0] > diagMid[0] && diagMid[0] > diagB[0]);
		assertEquals(diagA[0], diagB[0], 0.025f);
		assertEquals(diagA[1], diagB[1], 0.025f);

		// Sweep across box, sharp rect, pill, and circle including exact origin: always finite unit length
		float[][] shapes = {
				{100f, 60f, 12f},
				{100f, 60f, 0f},
				{50f, 12f, 12f},
				{16f, 16f, 16f}
		};
		for (float[] shape : shapes) {
			for (int ix = -4; ix <= 4; ix++) {
				for (int iy = -4; iy <= 4; iy++) {
					float px = shape[0] * (ix / 4f);
					float py = shape[1] * (iy / 4f);
					float[] n = LiquidGlassMath.roundedBoxNormal(px, py, shape[0], shape[1], shape[2]);
					assertFalse(Float.isNaN(n[0]) || Float.isNaN(n[1]));
					assertEquals(1f, (float) Math.hypot(n[0], n[1]), 1e-4f);
				}
			}
		}
	}

	@Test
	void refractionBendsInwardIsotropicallyAndClampsSafely() {
		// Flat interior (edge = 0): zero distortion
		float[] flat = LiquidGlassMath.refractionUv(0.5f, 0.5f, 0f, -1f, 0f, 960f, 540f);
		assertEquals(0.5f, flat[0], 1e-6f);
		assertEquals(0.5f, flat[1], 1e-6f);

		// Top edge (GUI normal = (0, -1)): bends DOWNWARD in screenUv (lower V = toward rect center!)
		float[] top = LiquidGlassMath.refractionUv(0.5f, 0.8f, 0f, -1f, 1f, 960f, 540f);
		assertEquals(0.5f, top[0], 1e-6f);
		assertTrue(top[1] < 0.8f);

		// Bottom edge (GUI normal = (0, +1)): bends UPWARD in screenUv (higher V = toward rect center!)
		float[] bottom = LiquidGlassMath.refractionUv(0.5f, 0.2f, 0f, 1f, 1f, 960f, 540f);
		assertEquals(0.5f, bottom[0], 1e-6f);
		assertTrue(bottom[1] > 0.2f);

		// Left edge (normal = (-1, 0)): bends RIGHTWARD (+U = inward)
		float[] left = LiquidGlassMath.refractionUv(0.2f, 0.5f, -1f, 0f, 1f, 960f, 540f);
		assertTrue(left[0] > 0.2f);
		assertEquals(0.5f, left[1], 1e-6f);

		// Physical-pixel displacement is isotropic on 16:9 widescreen
		float pxShiftX = Math.abs(left[0] - 0.2f) * 960f;
		float pxShiftY = Math.abs(top[1] - 0.8f) * 540f;
		assertEquals(pxShiftX, pxShiftY, 1e-3f);

		// Clamped safely to [0.002, 0.998] near screen borders
		float[] clampedLow = LiquidGlassMath.refractionUv(0.0f, 0.0f, 1f, -1f, 1f, 960f, 540f);
		assertEquals(LiquidGlassMath.UV_MIN, clampedLow[0], 1e-6f);
		assertEquals(LiquidGlassMath.UV_MIN, clampedLow[1], 1e-6f);
		float[] clampedHigh = LiquidGlassMath.refractionUv(1.0f, 1.0f, -1f, 1f, 1f, 960f, 540f);
		assertEquals(LiquidGlassMath.UV_MAX, clampedHigh[0], 1e-6f);
		assertEquals(LiquidGlassMath.UV_MAX, clampedHigh[1], 1e-6f);
	}

	@Test
	void adaptiveTintOpacityStaysTransparentNormallyAndBoostsOverBrightSky() {
		float darkCrystalLuma = 0.09f;
		float night = LiquidGlassMath.adaptiveTintOpacity(0.10f, darkCrystalLuma);
		float forest = LiquidGlassMath.adaptiveTintOpacity(0.42f, darkCrystalLuma);
		float horizon = LiquidGlassMath.adaptiveTintOpacity(0.65f, darkCrystalLuma);
		float brightSky = LiquidGlassMath.adaptiveTintOpacity(0.88f, darkCrystalLuma);
		float snow = LiquidGlassMath.adaptiveTintOpacity(0.98f, darkCrystalLuma);

		assertTrue(night >= 0.26f && night <= 0.30f);
		assertTrue(forest >= 0.28f && forest <= 0.36f);
		assertEquals(0.36f, horizon, 1e-4f);
		assertTrue(brightSky > horizon && brightSky < snow);
		assertEquals(0.52f, snow, 1e-4f);

		// Lighter frosted glass pills keep gentler boost over bright sky
		float lightPillOverSky = LiquidGlassMath.adaptiveTintOpacity(0.95f, 0.88f);
		assertTrue(lightPillOverSky < snow);
		assertTrue(lightPillOverSky >= 0.38f && lightPillOverSky <= 0.42f);
	}

	@Test
	void directionalFresnelHighlightsTopLeftAndSoftlyBouncesBottomRight() {
		float invSqrt2 = (float) (1.0 / Math.sqrt(2.0));
		float strength = 220f / 256f;

		float topLeft = LiquidGlassMath.rimIntensity(-invSqrt2, -invSqrt2, strength);
		float top = LiquidGlassMath.rimIntensity(0f, -1f, strength);
		float left = LiquidGlassMath.rimIntensity(-1f, 0f, strength);
		float bottomRight = LiquidGlassMath.rimIntensity(invSqrt2, invSqrt2, strength);
		float neutralSide = LiquidGlassMath.rimIntensity(0.83f, -0.55f, strength); // nearly orthogonal to L

		assertTrue(topLeft > top);
		assertTrue(top > left);
		assertTrue(topLeft > bottomRight);
		assertTrue(bottomRight > neutralSide);
		assertTrue(neutralSide > 0f);
		assertEquals(0f, LiquidGlassMath.rimIntensity(-invSqrt2, -invSqrt2, 0f), 1e-6f);
	}

	private static SPIRVModule compileWithShaderC(String name, String source, ShaderType type,
			int targetEnv, int envVersion, boolean zeroToOne) {
		long compiler = Shaderc.shaderc_compiler_initialize();
		long options = Shaderc.shaderc_compile_options_initialize();
		long result = 0L;
		try {
			Shaderc.shaderc_compile_options_set_target_env(options, targetEnv, envVersion);
			Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true);
			Shaderc.shaderc_compile_options_set_preserve_bindings(options, false);
			Shaderc.shaderc_compile_options_set_generate_debug_info(options);
			Shaderc.shaderc_compile_options_set_optimization_level(options, Shaderc.shaderc_optimization_level_zero);
			if (zeroToOne) {
				Shaderc.shaderc_compile_options_add_macro_definition(options, "RENDERPEARL_DEPTH_IS_ZERO_TO_ONE", "");
			}
			int kind = type == ShaderType.FRAGMENT ? Shaderc.shaderc_fragment_shader : Shaderc.shaderc_vertex_shader;
			result = Shaderc.shaderc_compile_into_spv(compiler, source, kind, name, "main", options);
			int status = Shaderc.shaderc_result_get_compilation_status(result);
			String error = Shaderc.shaderc_result_get_error_message(result);
			assertEquals(Shaderc.shaderc_compilation_status_success, status,
					"ShaderC failed for " + name + ": " + error);
			assertEquals(0L, Shaderc.shaderc_result_get_num_warnings(result),
					"ShaderC emitted warnings for " + name + ": " + error);

			ByteBuffer spvBytes = Shaderc.shaderc_result_get_bytes(result);
			assertNotNull(spvBytes, "ShaderC returned null SPIR-V bytes for " + name);
			ByteBuffer owned = MemoryUtil.memAlloc(spvBytes.remaining());
			owned.put(spvBytes).flip();
			return new SPIRVModule(owned, type);
		} finally {
			if (result != 0L) {
				Shaderc.shaderc_result_release(result);
			}
			Shaderc.shaderc_compile_options_release(options);
			Shaderc.shaderc_compiler_release(compiler);
		}
	}

	private static String readShader(String resourcePath) throws IOException {
		try (InputStream in = LiquidGlassTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
			assertNotNull(in, "Missing shader resource: " + resourcePath);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static void assertValidSpirv(ByteBuffer spv) {
		assertNotNull(spv);
		assertTrue(spv.remaining() >= 20, "SPIR-V output too small");
		ByteBuffer view = spv.duplicate().order(ByteOrder.LITTLE_ENDIAN);
		assertEquals(SPIRV_MAGIC, view.getInt(view.position()), "Invalid SPIR-V magic word");
	}

	private static Set<Integer> locations(java.util.List<SpvModule.Reflection.InterfaceVariable> vars) {
		return vars.stream().map(SpvModule.Reflection.InterfaceVariable::location).collect(Collectors.toSet());
	}

	private static Set<String> names(java.util.List<SpvModule.Reflection.InterfaceVariable> vars) {
		return vars.stream().map(SpvModule.Reflection.InterfaceVariable::name).collect(Collectors.toSet());
	}

	private static Set<String> descriptorNames(SpvModule.Reflection reflection) {
		return reflection.descriptors().stream().map(SpvModule.Reflection.Descriptor::name).collect(Collectors.toSet());
	}

	private static void assertNormal(float ex, float ey, float[] actual) {
		assertEquals(ex, actual[0], 1e-4f);
		assertEquals(ey, actual[1], 1e-4f);
	}
}
