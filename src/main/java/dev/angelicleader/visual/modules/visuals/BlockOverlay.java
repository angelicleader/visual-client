package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.world.phys.AABB;

/** Replaces the black outline of the targeted block with a coloured outline and an optional translucent fill. */
public class BlockOverlay extends Module {
	public final BoolSetting outline = add(new BoolSetting("Outline", true));
	public final BoolSetting glowCorners = add(new BoolSetting("3D Wireframe Glow", false));
	public final NumberSetting width = add(new NumberSetting("Line Width", 2, 0.5, 6, 0.5).visibleWhen(() -> outline.isEnabled() || glowCorners.isEnabled()));
	public final NumberSetting outlineOpacity = add(new NumberSetting("Outline Opacity", 100, 15, 100, 5, "%").visibleWhen(() -> outline.isEnabled() || glowCorners.isEnabled()));
	public final BoolSetting fill = add(new BoolSetting("Fill", true));
	public final NumberSetting expand = add(new NumberSetting("Expand", 0.002, 0.0, 0.030, 0.002));
	public final BoolSetting pulse = add(new BoolSetting("Pulse Glow", false));
	public final NumberSetting pulseSpeed = add(new NumberSetting("Pulse Speed", 1.5, 0.3, 4.0, 0.1).visibleWhen(() -> pulse.isEnabled()));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting outlineColor = add(new ColorSetting("Outline Color", 0xFFB48CFF).visibleWhen(() -> (outline.isEnabled() || glowCorners.isEnabled()) && !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting fillColor = add(new ColorSetting("Fill Color", 0x40B48CFF).visibleWhen(() -> fill.isEnabled() && !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final NumberSetting fillOpacity = add(new NumberSetting("Fill Opacity", 25, 5, 80, 5, "%").visibleWhen(() -> fill.isEnabled() && (useAccent.isEnabled() || rainbow.isEnabled())));

	public BlockOverlay() {
		super("Block Overlay", "Coloured outline and fill of the block you look at", Category.VISUALS);
	}

	/** {@code poseStack} is already translated to the block position (camera relative). */
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, BlockOutlineRenderState state) {
		double timeSec = System.currentTimeMillis() / 1000.0;
		float pulseMul = pulse.isEnabled()
				? (0.62f + 0.38f * (float) Math.sin(timeSec * pulseSpeed.get() * 3.5))
				: 1.0f;
		int baseLine;
		int baseFill;
		if (rainbow.isEnabled()) {
			int rb = FxGeometry.rainbow((float) ((timeSec * 0.22 * rainbowSpeed.get()) % 1.0));
			baseLine = rb;
			baseFill = WorldGeometry.withAlpha(rb, fillOpacity.floatValue() / 100f);
		} else if (useAccent.isEnabled()) {
			int accent = Theme.accent() | 0xFF000000;
			baseLine = accent;
			baseFill = WorldGeometry.withAlpha(accent, fillOpacity.floatValue() / 100f);
		} else {
			baseLine = outlineColor.argb();
			baseFill = fillColor.argb();
		}
		int line = WorldGeometry.withAlpha(baseLine, (outlineOpacity.floatValue() / 100f) * pulseMul);
		int fc = WorldGeometry.withAlpha(baseFill, pulseMul);
		double inflate = expand.get();
		boolean drawFill = fill.isEnabled();
		boolean drawGlow = glowCorners.isEnabled();
		float beamHalfW = Math.max(0.004f, width.floatValue() * 0.004f);

		if (drawFill || drawGlow) {
			collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buf) -> {
				for (AABB box : state.shape().toAabbs()) {
					AABB expanded = box.inflate(inflate);
					if (drawFill) {
						WorldGeometry.box(pose, buf, expanded, fc);
					}
					if (drawGlow) {
						FxGeometry.boxWireframe(pose, buf, expanded, beamHalfW, line);
					}
				}
			});
		}
		if (outline.isEnabled()) {
			float w = Minecraft.getInstance().getWindow().getAppropriateLineWidth() * width.floatValue() / 2f;
			collector.submitShapeOutline(poseStack, state.shape(), RenderTypes.linesTranslucent(), line, Math.max(1f, w), state.isTranslucent());
		}
	}
}
