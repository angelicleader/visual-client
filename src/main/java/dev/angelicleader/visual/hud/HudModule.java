package dev.angelicleader.visual.hud;

import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A draggable HUD element. Position is stored as a fraction of the screen (so it survives resizes) in two hidden
 * settings; size is measured each frame by {@link #draw}.
 */
public abstract class HudModule extends Module {
	public final NumberSetting posX;
	public final NumberSetting posY;
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));
	protected float width = 60;
	protected float height = 16;

	protected HudModule(String name, String description, float defaultX, float defaultY) {
		super(name, description, Category.HUD);
		posX = add(new NumberSetting("X", defaultX, 0, 1, 0).visibleWhen(() -> false));
		posY = add(new NumberSetting("Y", defaultY, 0, 1, 0).visibleWhen(() -> false));
	}

	/**
	 * Draws the element with its top-left at (0,0) in element units and returns its size.
	 *
	 * @param preview true inside the HUD editor: draw sample content when there is nothing to show
	 */
	protected abstract void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview);

	/** Whether there is something to draw right now (outside the editor). */
	public boolean shouldDraw() {
		return true;
	}

	public final void render(GuiGraphicsExtractor g, DeltaTracker delta, int screenW, int screenH, boolean preview) {
		float s = scale.floatValue();
		float x = getX(screenW);
		float y = getY(screenH);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		draw(g, delta, preview);
		g.pose().popMatrix();
	}

	public float getX(int screenW) {
		return clamp((float) (posX.get() * screenW), 0, Math.max(0, screenW - getScaledWidth()));
	}

	public float getY(int screenH) {
		return clamp((float) (posY.get() * screenH), 0, Math.max(0, screenH - getScaledHeight()));
	}

	public void setPosition(float x, float y, int screenW, int screenH) {
		posX.set(screenW <= 0 ? 0 : (double) clamp(x, 0, screenW - getScaledWidth()) / screenW);
		posY.set(screenH <= 0 ? 0 : (double) clamp(y, 0, screenH - getScaledHeight()) / screenH);
	}

	public float getWidth() {
		return width;
	}

	public float getHeight() {
		return height;
	}

	public float getScaledWidth() {
		return width * scale.floatValue();
	}

	public float getScaledHeight() {
		return height * scale.floatValue();
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}
}
