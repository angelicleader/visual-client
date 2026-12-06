package dev.angelicleader.visual.modules.hud;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Fonts;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Enabled modules, longest first, right-aligned, sliding in and out. */
public class ArrayListHud extends HudModule {
	private final Map<Module, Animation> anims = new HashMap<>();

	public ArrayListHud() {
		super("ArrayList", "List of enabled modules", 1 - 16 / 1920f, 16 / 1080f);
		setDescriptionRu("Список включённых модулей");
		setNameRu("Список модулей");
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		float size = 13;
		float rowH = 22;
		List<Module> mods = new ArrayList<>();
		for (Module m : VisualClient.get().modules().getModules()) {
			if (!m.isVisibleInArrayList()) {
				continue;
			}
			Animation a = anims.computeIfAbsent(m, k -> new Animation(m.isEnabled() ? 1 : 0, 220, Easing.OUT_CUBIC));
			a.animateTo(m.isEnabled() ? 1 : 0);
			if (a.get() > 0.01) {
				mods.add(m);
			}
		}
		mods.sort(Comparator.comparingDouble((Module m) -> Fonts.width(dev.angelicleader.visual.gui.Lang.name(m), size, false)).reversed());
		float maxW = 90;
		for (Module m : mods) {
			maxW = Math.max(maxW, Fonts.width(dev.angelicleader.visual.gui.Lang.name(m), size, false) + 22);
		}
		width = maxW;
		float y = 0;
		int i = 0;
		for (Module m : mods) {
			float t = anims.get(m).getFloat();
			float w = Fonts.width(dev.angelicleader.visual.gui.Lang.name(m), size, false) + 22;
			float x = width - w + (1 - t) * (w + 6);
			float h = rowH * t;
			int accent = ColorUtil.lerp(Theme.accent(), Theme.accent2(), mods.size() <= 1 ? 0 : i / (float) (mods.size() - 1));
			dev.angelicleader.visual.hud.HudStyle.card(g, x, y, w, h, 6, t);
			Render2D.rect(g, x + w - 4, y + 4, 2.5f, Math.max(0, h - 8), 1.25f, ColorUtil.multiplyAlpha(accent, t));
			Fonts.draw(g, dev.angelicleader.visual.gui.Lang.name(m), x + 9, y + (h - size) / 2f + 0.5f, size, ColorUtil.multiplyAlpha(Theme.TEXT, t), false);
			y += h + 1;
			i++;
		}
		height = Math.max(rowH, y);
	}

	@Override
	public float getX(int screenW) {
		// anchored by its right edge so it grows to the left
		return Math.max(0, Math.min(screenW - getScaledWidth(), (float) (posX.get() * screenW) - getScaledWidth()));
	}

	@Override
	public void setPosition(float x, float y, int screenW, int screenH) {
		super.setPosition(x, y, screenW, screenH);
		posX.set(Math.min(1.0, (x + getScaledWidth()) / (double) screenW));
	}
}
