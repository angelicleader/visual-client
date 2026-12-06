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
	public final NumberSetting width = add(new NumberSetting("Line Width", 2, 0.5, 6, 0.5).visibleWhen(outline::isEnabled));
	public final BoolSetting fill = add(new BoolSetting("Fill", true));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting outlineColor = add(new ColorSetting("Outline Color", 0xFFB48CFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final ColorSetting fillColor = add(new ColorSetting("Fill Color", 0x40B48CFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final NumberSetting fillOpacity = add(new NumberSetting("Fill Opacity", 25, 5, 80, 5, "%").visibleWhen(useAccent::isEnabled));

	public BlockOverlay() {
		super("Block Overlay", "Coloured outline and fill of the block you look at", Category.VISUALS);
		setDescriptionRu("Цветная обводка и заливка блока под прицелом");
		setNameRu("Обводка блока");
	}

	/** {@code poseStack} is already translated to the block position (camera relative). */
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, BlockOutlineRenderState state) {
		int accent = Theme.accent();
		int line = useAccent.isEnabled() ? accent | 0xFF000000 : outlineColor.argb();
		int fc = useAccent.isEnabled() ? WorldGeometry.withAlpha(accent | 0xFF000000, fillOpacity.floatValue() / 100f) : fillColor.argb();
		if (fill.isEnabled()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buf) -> {
				for (AABB box : state.shape().toAabbs()) {
					WorldGeometry.box(pose, buf, box.inflate(0.002), fc);
				}
			});
		}
		if (outline.isEnabled()) {
			float w = Minecraft.getInstance().getWindow().getAppropriateLineWidth() * width.floatValue() / 2f;
			collector.submitShapeOutline(poseStack, state.shape(), RenderTypes.linesTranslucent(), line, Math.max(1f, w), state.isTranslucent());
		}
	}
}
