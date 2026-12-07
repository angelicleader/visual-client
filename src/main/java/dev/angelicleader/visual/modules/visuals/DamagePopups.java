package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import dev.angelicleader.visual.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Tracks client-observed health changes on nearby loaded living entities and renders
 * rising camera-facing 3D world-space quad numbers (e.g. "-7", "+4").
 */
public class DamagePopups extends Module {
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.5, 0.1));
	public final NumberSetting duration = add(new NumberSetting("Duration", 1.2, 0.4, 3.0, 0.1, "s"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 100, 20, 100, 5, "%"));
	public final NumberSetting riseHeight = add(new NumberSetting("Rise Height", 0.85, 0.20, 2.00, 0.05));
	public final NumberSetting maxRange = add(new NumberSetting("Max Range", 48, 8, 96, 4));
	public final NumberSetting minDelta = add(new NumberSetting("Min Change", 0.1, 0.1, 4.0, 0.1));
	public final BoolSetting showHeals = add(new BoolSetting("Show Heals", true));
	public final BoolSetting showGlow = add(new BoolSetting("Glow Backdrop", true));
	public final BoolSetting critHighlight = add(new BoolSetting("Heavy Hit Boost", true));
	public final BoolSetting playersOnly = add(new BoolSetting("Players Only", false));
	public final BoolSetting includeSelf = add(new BoolSetting("Include Self", false));
	public final ColorSetting damageColor = add(new ColorSetting("Damage Color", 0xFFFF4D5E));
	public final ColorSetting healColor = add(new ColorSetting("Heal Color", 0xFF5BD08A).visibleWhen(() -> showHeals.isEnabled()));

	private static final int MAX_POPUPS = 64;

	private record Popup(double x, double y, double z, double driftX, double driftZ,
			String text, boolean heal, boolean heavy, long createdMs) {
	}

	private final Map<Integer, Float> lastHealth = new HashMap<>();
	private final List<Popup> popups = new ArrayList<>();
	private final Random rng = new Random();
	private int lastPlayerId = Integer.MIN_VALUE;

	public DamagePopups() {
		super("Damage Popups", "Floating 3D damage and heal numbers on nearby entities", Category.VISUALS);
	}

	/** Formats a signed health delta cleanly for 3D quad-digit rendering (e.g. "-7", "+4", "-2.5"). */
	public static String formatHealthDelta(float delta) {
		String sign = delta >= 0f ? "+" : "-";
		float abs = Math.abs(delta);
		float roundedInt = Math.round(abs);
		if (Math.abs(abs - roundedInt) < 0.05f) {
			return sign + Math.max(1, (int) roundedInt);
		}
		float tenths = Math.round(abs * 10f) / 10f;
		if (Math.abs(tenths - Math.round(tenths)) < 0.05f) {
			return sign + Math.max(1, Math.round(tenths));
		}
		return sign + String.format(Locale.ROOT, "%.1f", tenths);
	}

	/** Elastic pop-in and gentle exit scale multiplier for a popup at progress {@code [0, 1]}. */
	public static float popupScale(float baseScale, float progress) {
		float p = Math.max(0f, Math.min(1f, progress));
		float enter = p < 0.18f ? (float) Easing.OUT_BACK.apply(p / 0.18f) : 1f;
		float exit = p > 0.75f ? 1f - 0.25f * ((p - 0.75f) / 0.25f) : 1f;
		return Math.max(0.05f, baseScale * enter * exit);
	}

	/** Smooth opacity envelope for a floating damage popup. */
	public static float popupAlpha(float progress) {
		if (progress <= 0f || progress >= 1f) {
			return 0f;
		}
		if (progress < 0.08f) {
			return progress / 0.08f;
		}
		if (progress > 0.65f) {
			float t = (progress - 0.65f) / 0.35f;
			return Math.max(0f, (1f - t) * (1f - t));
		}
		return 1f;
	}

	/** Vertical rise distance in blocks over lifetime progress {@code [0, 1]}. */
	public static float popupRise(float progress) {
		return 0.85f * (float) Easing.OUT_QUAD.apply(progress);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (level == null || player == null) {
			lastHealth.clear();
			popups.clear();
			lastPlayerId = Integer.MIN_VALUE;
			return;
		}
		if (player.getId() != lastPlayerId) {
			lastPlayerId = player.getId();
			lastHealth.clear();
			popups.clear();
		}

		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		double rangeSq = maxRange.get() * maxRange.get();
		float threshold = minDelta.floatValue();
		boolean selfOk = includeSelf.isEnabled();
		boolean onlyPlayers = playersOnly.isEnabled();
		Set<Integer> seenIds = new HashSet<>();

		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || living.isRemoved()) {
				continue;
			}
			if (entity == player && !selfOk) {
				continue;
			}
			if (onlyPlayers && !(living instanceof Player)) {
				continue;
			}
			if (living.distanceToSqr(player) > rangeSq) {
				continue;
			}
			int id = living.getId();
			seenIds.add(id);
			float hp = Math.max(0f, living.getHealth() + living.getAbsorptionAmount());
			Float prev = lastHealth.put(id, hp);
			if (prev != null) {
				float delta = hp - prev;
				if (delta <= -threshold) {
					spawnPopup(living, delta, false, Math.abs(delta) >= 6.0f, now);
				} else if (delta >= threshold && showHeals.isEnabled()) {
					spawnPopup(living, delta, true, false, now);
				}
			}
		}

		// Prune entities no longer loaded nearby to avoid stale health entries
		lastHealth.keySet().removeIf(id -> !seenIds.contains(id));

		Iterator<Popup> it = popups.iterator();
		while (it.hasNext()) {
			if (now - it.next().createdMs > durMs) {
				it.remove();
			}
		}
	}

	private void spawnPopup(LivingEntity target, float delta, boolean heal, boolean heavy, long now) {
		double jx = (rng.nextDouble() - 0.5) * 0.45;
		double jz = (rng.nextDouble() - 0.5) * 0.45;
		double driftX = (rng.nextDouble() - 0.5) * 0.25;
		double driftZ = (rng.nextDouble() - 0.5) * 0.25;
		popups.add(new Popup(
				target.getX() + jx,
				target.getY() + target.getBbHeight() + 0.22,
				target.getZ() + jz,
				driftX, driftZ,
				formatHealthDelta(delta), heal, heavy, now));
		while (popups.size() > MAX_POPUPS) {
			popups.removeFirst();
		}
	}

	@Override
	protected void onDisable() {
		lastHealth.clear();
		popups.clear();
		lastPlayerId = Integer.MIN_VALUE;
	}

	public int activePopupCount() {
		return popups.size();
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (popups.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		long durMs = Math.max(100L, Math.round(duration.get() * 1000.0));
		float baseScale = scale.floatValue();
		float baseAlpha = opacity.floatValue() / 100f;
		float riseScale = riseHeight.floatValue() / 0.85f;
		boolean glowOn = showGlow.isEnabled();
		boolean boostHeavy = critHighlight.isEnabled();
		int dmgCol = damageColor.argb() | 0xFF000000;
		int hlCol = healColor.argb() | 0xFF000000;
		Vec3 cam = camera.pos;
		Vector3f right = Visual3dGeo.cameraRight(camera);
		Vector3f up = Visual3dGeo.cameraUp(camera);
		Vector3f forward = Visual3dGeo.cameraForward(camera);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Popup popup : popups) {
				float p = (now - popup.createdMs) / (float) durMs;
				if (p >= 1f) {
					continue;
				}
				float alpha = popupAlpha(p) * baseAlpha;
				if (alpha <= 0.01f) {
					continue;
				}
				float rise = popupRise(p) * riseScale;
				boolean isHeavy = boostHeavy && popup.heavy && !popup.heal;
				float pxSize = 0.042f * popupScale(baseScale * (isHeavy ? 1.25f : 1.0f), p);
				int col = popup.heal ? hlCol : (isHeavy ? WorldGeometry.lerpColor(dmgCol, 0xFFFFD166, 0.45f) : dmgCol);

				float cx = (float) (popup.x + popup.driftX * p - cam.x);
				float cy = (float) (popup.y + rise - cam.y);
				float cz = (float) (popup.z + popup.driftZ * p - cam.z);

				// Subtle luminous aura behind the 3D floating number
				if (glowOn) {
					Visual3dGeo.glowOrb(pose, buf, cx + forward.x * 0.008f, cy + forward.y * 0.008f, cz + forward.z * 0.008f,
							right, up, pxSize * 5.2f, col, alpha * 0.22f, 8);
				}

				// Crisp camera-facing 3D quad pixel-digits
				Visual3dGeo.drawBillboardText(pose, buf, popup.text, cx, cy, cz, right, up, forward, pxSize, col, alpha);
			}
		});
	}
}
