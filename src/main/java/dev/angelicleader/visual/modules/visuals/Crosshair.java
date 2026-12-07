package dev.angelicleader.visual.modules.visuals;

import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.render.Render2D;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.EntityHitResult;

/** Replaces the vanilla crosshair with a rounded, configurable one. */
public class Crosshair extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Cross", "Cross", "Dot", "Circle", "T-Shape"));
	private final NumberSetting length = add(new NumberSetting("Length", 4, 1, 10, 0.5)
			.visibleWhen(() -> style.is("Cross") || style.is("T-Shape")));
	private final NumberSetting gap = add(new NumberSetting("Gap", 2.5, 0, 8, 0.5)
			.visibleWhen(() -> !style.is("Dot")));
	private final NumberSetting thickness = add(new NumberSetting("Thickness", 1.5, 0.5, 4, 0.5)
			.visibleWhen(() -> !style.is("Dot")));
	private final BoolSetting dot = add(new BoolSetting("Dot", true).visibleWhen(() -> !style.is("Dot")));
	public final NumberSetting dotSize = add(new NumberSetting("Dot Size", 1.0, 0.5, 4.0, 0.25)
			.visibleWhen(() -> dot.isEnabled() || style.is("Dot")));
	public final BoolSetting outline = add(new BoolSetting("Outline", true));
	public final NumberSetting outlineWidth = add(new NumberSetting("Outline Width", 0.5, 0.25, 2.0, 0.25)
			.visibleWhen(outline::isEnabled));
	public final ColorSetting outlineColor = add(new ColorSetting("Outline Color", 0x80000000)
			.visibleWhen(outline::isEnabled));
	private final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFFFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 100, 10, 100, 5, "%"));
	public final BoolSetting dynamicSpread = add(new BoolSetting("Dynamic Spread", false)
			.visibleWhen(() -> !style.is("Dot")));
	public final NumberSetting spreadAmount = add(new NumberSetting("Spread Amount", 3.0, 0.5, 10.0, 0.5)
			.visibleWhen(() -> !style.is("Dot") && dynamicSpread.isEnabled()));
	public final BoolSetting targetHighlight = add(new BoolSetting("Target Highlight", false));
	public final ColorSetting targetColor = add(new ColorSetting("Target Color", 0xFFFF5566)
			.visibleWhen(targetHighlight::isEnabled));
	public final BoolSetting hideInThirdPerson = add(new BoolSetting("Hide in Third Person", false));

	public Crosshair() {
		super("Crosshair", "Rounded custom crosshair", Category.VISUALS);
	}

	/** Computes effective gap including optional attack-cooldown / movement spread. */
	public static float effectiveGap(float baseGap, float attackStrength, boolean dynamic, float spread) {
		if (!dynamic) {
			return baseGap;
		}
		float deficit = Math.max(0f, Math.min(1f, 1f - attackStrength));
		return baseGap + deficit * Math.max(0f, spread);
	}

	/** Resolves active crosshair colour given an optional accent override and entity target state. */
	public int resolveColor(int accentArgb, boolean hasTarget) {
		int base = hasTarget && targetHighlight.isEnabled()
				? targetColor.argb()
				: (useAccent.isEnabled() ? accentArgb : color.argb());
		return ColorUtil.multiplyAlpha(base, opacity.floatValue() / 100f);
	}

	public void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (hideInThirdPerson.isEnabled() && mc.options != null && !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		float cx = g.guiWidth() / 2f;
		float cy = g.guiHeight() / 2f;
		float l = length.floatValue();
		float attackStrength = mc.player != null ? mc.player.getAttackStrengthScale(0f) : 1f;
		float gp = effectiveGap(gap.floatValue(), attackStrength, dynamicSpread.isEnabled(), spreadAmount.floatValue());
		float t = thickness.floatValue();
		boolean hasTarget = mc.crosshairPickEntity != null || mc.hitResult instanceof EntityHitResult;
		int accent = VisualClient.get() != null ? Theme.accent() : color.argb();
		int c = resolveColor(accent, hasTarget);
		float ow = outlineWidth.floatValue();
		int outCol = ColorUtil.multiplyAlpha(outlineColor.argb(), opacity.floatValue() / 100f);
		float r = t / 2f;

		if (style.is("Circle")) {
			float rad = Math.max(1.5f, gp + t * 0.5f);
			if (outline.isEnabled()) {
				Render2D.outline(g, cx - rad - ow, cy - rad - ow, (rad + ow) * 2f, (rad + ow) * 2f, rad + ow, t + ow * 2f, outCol);
			}
			Render2D.outline(g, cx - rad, cy - rad, rad * 2f, rad * 2f, rad, t, c);
		} else if (style.is("Cross") || style.is("T-Shape")) {
			float[][] bars = style.is("T-Shape")
					? new float[][] {
							{cx - t / 2f, cy + gp, t, l},
							{cx - gp - l, cy - t / 2f, l, t},
							{cx + gp, cy - t / 2f, l, t}
					}
					: new float[][] {
							{cx - t / 2f, cy - gp - l, t, l},
							{cx - t / 2f, cy + gp, t, l},
							{cx - gp - l, cy - t / 2f, l, t},
							{cx + gp, cy - t / 2f, l, t}
					};
			for (float[] b : bars) {
				if (outline.isEnabled()) {
					Render2D.rect(g, b[0] - ow, b[1] - ow, b[2] + ow * 2f, b[3] + ow * 2f, r + ow, outCol);
				}
				Render2D.rect(g, b[0], b[1], b[2], b[3], r, c);
			}
		}

		if (style.is("Dot") || dot.isEnabled()) {
			float dotRad = (style.is("Dot") ? Math.max(1.0f, dotSize.floatValue() * 1.25f) : (t / 2f) * dotSize.floatValue());
			if (outline.isEnabled()) {
				Render2D.circle(g, cx, cy, dotRad + ow, outCol);
			}
			Render2D.circle(g, cx, cy, dotRad, c);
		}
	}
}
