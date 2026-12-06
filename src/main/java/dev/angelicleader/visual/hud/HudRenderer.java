package dev.angelicleader.visual.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.HudEditorScreen;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Ui;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws every enabled HUD module in 1080p reference pixels; registered as one Fabric HUD element after the vanilla ones. */
public final class HudRenderer {
	private HudRenderer() {
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		if (mc.gui.screen() instanceof HudEditorScreen) {
			// the editor draws the elements itself, above its dimmed background
			return;
		}
		renderAll(g, delta, false);
	}

	/** Draws every enabled HUD module; {@code editor} = sample content for empty elements. */
	public static void renderAll(GuiGraphicsExtractor g, DeltaTracker delta, boolean editor) {
		float k = Ui.px();
		int w = Math.round(g.guiWidth() / k);
		int h = Math.round(g.guiHeight() / k);
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		for (Module m : VisualClient.get().modules().getModules()) {
			if (m instanceof HudModule hud && hud.isEnabled() && (editor || hud.shouldDraw())) {
				hud.render(g, delta, w, h, editor);
			}
		}
		g.pose().popMatrix();
	}
}
