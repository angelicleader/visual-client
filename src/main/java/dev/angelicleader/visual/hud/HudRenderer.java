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
		boolean editor = mc.gui.screen() instanceof HudEditorScreen;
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
