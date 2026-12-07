package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;

/**
 * Renders soft glowing 3D rings and subtle vertical light pillars under nearby dropped ItemEntities,
 * color-coded by item rarity (Common / Uncommon / Rare / Epic) or client accent color.
 */
public class ItemGlow extends Module {
	public final NumberSetting range = add(new NumberSetting("Range", 32, 8, 64, 4, "m"));
	public final BoolSetting showRing = add(new BoolSetting("Floor Ring", true));
	public final NumberSetting ringRadius = add(new NumberSetting("Ring Radius", 0.42, 0.2, 0.9, 0.04).visibleWhen(() -> showRing.isEnabled()));
	public final BoolSetting showPillar = add(new BoolSetting("Light Pillar", true));
	public final NumberSetting pillarHeight = add(new NumberSetting("Pillar Height", 1.1, 0.0, 3.0, 0.1).visibleWhen(() -> showPillar.isEnabled()));
	public final BoolSetting rarityHeightBoost = add(new BoolSetting("Rarity Pillar Boost", true).visibleWhen(() -> showPillar.isEnabled()));
	public final NumberSetting pulseSpeed = add(new NumberSetting("Pulse Speed", 1.0, 0.0, 3.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 70, 10, 100, 5, "%"));
	public final ModeSetting colorMode = add(new ModeSetting("Color Mode", "Rarity", "Rarity", "Accent", "Custom", "Rainbow"));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> colorMode.is("Rainbow")));
	public final ColorSetting customColor = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> colorMode.is("Custom")));
	public final BoolSetting groundedOnly = add(new BoolSetting("Grounded Only", false));
	public final BoolSetting rareOnly = add(new BoolSetting("Rare+ Only", false));
	public final BoolSetting distanceFade = add(new BoolSetting("Distance Fade", true));

	public static final int COLOR_COMMON = 0xFFE6ECF8;
	public static final int COLOR_UNCOMMON = 0xFFFFE066;
	public static final int COLOR_RARE = 0xFF5AE8FF;
	public static final int COLOR_EPIC = 0xFFD96BFF;

	public ItemGlow() {
		super("Item Glow", "Soft glowing rings and light pillars under dropped items", Category.VISUALS);
	}

	/** Pure-Java rarity to ARGB color mapping. */
	public static int colorForRarity(Rarity rarity) {
		if (rarity == null) {
			return COLOR_COMMON;
		}
		return switch (rarity) {
			case COMMON -> COLOR_COMMON;
			case UNCOMMON -> COLOR_UNCOMMON;
			case RARE -> COLOR_RARE;
			case EPIC -> COLOR_EPIC;
		};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			return;
		}
		double maxR = range.get();
		double maxRSq = maxR * maxR;
		boolean drawRing = showRing.isEnabled();
		float baseRadius = ringRadius.floatValue();
		boolean drawPillar = showPillar.isEnabled();
		float pillarH = pillarHeight.floatValue();
		boolean boostRarity = rarityHeightBoost.isEnabled();
		float pSpeed = pulseSpeed.floatValue();
		float alpha = opacity.floatValue() / 100f;
		String mode = colorMode.get();
		float rbSpeed = rainbowSpeed.floatValue();
		int accentCol = FxGeometry.resolveColor(true, customColor.argb());
		int customCol = customColor.argb() | 0xFF000000;
		boolean onlyGround = groundedOnly.isEnabled();
		boolean onlyRare = rareOnly.isEnabled();
		boolean doFade = distanceFade.isEnabled();
		float partial = camera.cameraEntityPartialTicks;
		Vec3 cam = camera.pos;
		double timeSec = (System.currentTimeMillis() % 120_000L) / 1000.0;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Entity entity : level.entitiesForRendering()) {
				if (!(entity instanceof ItemEntity item)) {
					continue;
				}
				if (onlyGround && !item.onGround()) {
					continue;
				}
				ItemStack stack = item.getItem();
				if (stack.isEmpty()) {
					continue;
				}
				if (onlyRare && stack.getRarity() == Rarity.COMMON) {
					continue;
				}
				Vec3 pos = item.getPosition(partial);
				double distSq = pos.distanceToSqr(cam);
				if (distSq > maxRSq) {
					continue;
				}
				float dist = (float) Math.sqrt(distSq);
				float distFade = doFade
						? (1f - Math.max(0f, (dist - (float) maxR * 0.78f) / Math.max(1f, (float) maxR * 0.22f)))
						: 1.0f;
				if (distFade <= 0.02f) {
					continue;
				}

				int col;
				if ("Rainbow".equalsIgnoreCase(mode)) {
					col = FxGeometry.rainbow((float) ((timeSec * 0.25 * rbSpeed + item.bobOffs * 0.2) % 1.0));
				} else if ("Accent".equalsIgnoreCase(mode)) {
					col = accentCol;
				} else if ("Custom".equalsIgnoreCase(mode)) {
					col = customCol;
				} else {
					col = colorForRarity(stack.getRarity());
				}
				int brightCol = WorldGeometry.lerpColor(col, 0xFFFFFFFF, 0.35f);

				float ix = (float) (pos.x - cam.x);
				float iy = (float) (pos.y - cam.y + 0.03);
				float iz = (float) (pos.z - cam.z);

				float pulse = pSpeed > 0f
						? (0.90f + 0.14f * Mth.sin((float) (timeSec * 3.2 * pSpeed + item.bobOffs * 3.0)))
						: 1.0f;
				float rOuter = baseRadius * pulse;
				float rInner = rOuter * 0.42f;
				float a = alpha * distFade;

				if (drawRing) {
					// Soft glowing outer halo ring
					FxGeometry.ring(pose, buf, ix, iy, iz, rInner, rOuter, 20,
							WorldGeometry.withAlpha(brightCol, a * 0.78f),
							WorldGeometry.withAlpha(col, 0.0f));
					// Crisp bright inner core disc
					FxGeometry.ring(pose, buf, ix, iy + 0.004f, iz, 0.02f, rInner * 0.95f, 16,
							WorldGeometry.withAlpha(brightCol, a * 0.42f),
							WorldGeometry.withAlpha(col, a * 0.65f));
				}

				// Subtle tapered vertical light pillar
				if (drawPillar && pillarH > 0.05f) {
					float rarityBoost = boostRarity
							? (stack.getRarity() == Rarity.EPIC ? 1.35f : stack.getRarity() == Rarity.RARE ? 1.18f : 1.0f)
							: 1.0f;
					float pH = pillarH * rarityBoost;
					float pRad = baseRadius * 0.26f;
					FxGeometry.verticalCylinder(pose, buf, ix, iy, iz, pRad, pRad * 0.35f, pH, 12,
							WorldGeometry.withAlpha(col, a * 0.45f),
							WorldGeometry.withAlpha(col, 0.0f));
				}
			}
		});
	}
}
