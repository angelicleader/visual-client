package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Automatically records the player's last death coordinates + dimension, notifies via Pulse toast,
 * and draws a tall glowing 3D beacon beam until cleared (reaching within 4 blocks or toggling).
 */
public class DeathMarker extends Module {
	public static final double AUTO_CLEAR_RADIUS = 4.0;
	private static final float BEAM_HEIGHT = 180.0f;

	public final NumberSetting beamWidth = add(new NumberSetting("Beam Width", 0.35, 0.1, 1.2, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 65, 15, 100, 5, "%"));
	public final BoolSetting autoClear = add(new BoolSetting("Auto Clear", true));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", false));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFF4D5E).visibleWhen(() -> !useAccent.isEnabled()));

	public record Marker(double x, double y, double z, String dimensionId) {
	}

	private Marker marker;
	private boolean wasDead;

	public DeathMarker() {
		super("Death Marker", "Marks your last death location with a 3D beacon beam and notification", Category.VISUALS);
	}

	public Marker currentMarker() {
		return marker;
	}

	public void setMarker(Marker marker) {
		this.marker = marker;
	}

	public void clearMarker() {
		this.marker = null;
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc == null ? null : mc.player;
		ClientLevel level = mc == null ? null : mc.level;
		if (player == null || level == null) {
			wasDead = false;
			return;
		}
		String dimId = level.dimension().identifier().toString();
		boolean dead = player.isDeadOrDying() || player.getHealth() <= 0f;
		if (dead && !wasDead) {
			marker = new Marker(player.getX(), player.getY(), player.getZ(), dimId);
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				vc.notifications().push("Death Marker", formatCoordinates(marker), Notification.Type.WARNING, 5500);
			}
		}
		wasDead = dead;

		if (!dead && marker != null && autoClear.isEnabled()
				&& shouldAutoClear(player.getX(), player.getY(), player.getZ(), dimId, marker, AUTO_CLEAR_RADIUS)) {
			marker = null;
			VisualClient vc = VisualClient.get();
			if (vc != null) {
				vc.notifications().push("Death Marker", "Reached death location, marker cleared", Notification.Type.INFO, 2500);
			}
		}
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Marker m = this.marker;
		Minecraft mc = Minecraft.getInstance();
		if (m == null || mc == null || mc.level == null) {
			return;
		}
		String currentDim = mc.level.dimension().identifier().toString();
		if (!currentDim.equals(m.dimensionId())) {
			return;
		}

		Vec3 cam = camera.pos;
		float bx = (float) (m.x() - cam.x);
		float by = (float) (m.y() - cam.y);
		float bz = (float) (m.z() - cam.z);

		float outerR = beamWidth.floatValue();
		float innerR = outerR * 0.44f;
		float alpha = opacity.floatValue() / 100.0f;
		int base = resolveColor();
		int core = WorldGeometry.lerpColor(base, 0xFFFFFFFF, 0.65f);
		float time = (System.nanoTime() % 6_000_000_000L) / 1_000_000_000.0f;
		float spin = time * (float) (Math.PI * 2.0 / 6.0);
		float pulse = 0.85f + 0.15f * Mth.sin(time * 4.0f);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			// Rotating luminous inner square core
			int coreBot = WorldGeometry.withAlpha(core, Math.min(1f, alpha * 0.95f * pulse));
			int coreTop = WorldGeometry.withAlpha(core, alpha * 0.18f);
			for (int i = 0; i < 4; i++) {
				float a0 = spin + i * (float) (Math.PI * 0.5);
				float a1 = spin + (i + 1) * (float) (Math.PI * 0.5);
				WorldGeometry.quad(pose, buf,
						new float[]{bx + Mth.cos(a0) * innerR, by - 1.0f, bz + Mth.sin(a0) * innerR},
						new float[]{bx + Mth.cos(a1) * innerR, by - 1.0f, bz + Mth.sin(a1) * innerR},
						new float[]{bx + Mth.cos(a1) * innerR, by + BEAM_HEIGHT, bz + Mth.sin(a1) * innerR},
						new float[]{bx + Mth.cos(a0) * innerR, by + BEAM_HEIGHT, bz + Mth.sin(a0) * innerR},
						coreBot, coreBot, coreTop, coreTop);
			}

			// Soft 8-sided outer glowing beam
			int outerBot = WorldGeometry.withAlpha(base, alpha * 0.48f);
			int outerTop = WorldGeometry.withAlpha(base, alpha * 0.04f);
			int segs = 8;
			for (int i = 0; i < segs; i++) {
				float a0 = -spin * 0.5f + (float) (i * Math.PI * 2.0 / segs);
				float a1 = -spin * 0.5f + (float) ((i + 1) * Math.PI * 2.0 / segs);
				WorldGeometry.quad(pose, buf,
						new float[]{bx + Mth.cos(a0) * outerR, by - 1.0f, bz + Mth.sin(a0) * outerR},
						new float[]{bx + Mth.cos(a1) * outerR, by - 1.0f, bz + Mth.sin(a1) * outerR},
						new float[]{bx + Mth.cos(a1) * outerR * 1.15f, by + BEAM_HEIGHT, bz + Mth.sin(a1) * outerR * 1.15f},
						new float[]{bx + Mth.cos(a0) * outerR * 1.15f, by + BEAM_HEIGHT, bz + Mth.sin(a0) * outerR * 1.15f},
						outerBot, outerBot, outerTop, outerTop);
			}

			// Glowing ground halo ring at death spot
			int ringSegs = 24;
			float rInner = outerR * 1.15f;
			float rOuter = outerR * (1.75f + 0.25f * pulse);
			int rInCol = WorldGeometry.withAlpha(core, alpha * 0.85f);
			int rOutCol = WorldGeometry.withAlpha(base, alpha * 0.08f);
			for (int i = 0; i < ringSegs; i++) {
				float a0 = (float) (i * Math.PI * 2.0 / ringSegs);
				float a1 = (float) ((i + 1) * Math.PI * 2.0 / ringSegs);
				WorldGeometry.quad(pose, buf,
						new float[]{bx + Mth.cos(a0) * rInner, by + 0.08f, bz + Mth.sin(a0) * rInner},
						new float[]{bx + Mth.cos(a1) * rInner, by + 0.08f, bz + Mth.sin(a1) * rInner},
						new float[]{bx + Mth.cos(a1) * rOuter, by + 0.08f, bz + Mth.sin(a1) * rOuter},
						new float[]{bx + Mth.cos(a0) * rOuter, by + 0.08f, bz + Mth.sin(a0) * rOuter},
						rInCol, rInCol, rOutCol, rOutCol);
			}
		});
	}

	private int resolveColor() {
		if (useAccent.isEnabled() && VisualClient.get() != null) {
			return Theme.accent() | 0xFF000000;
		}
		return color.argb() | 0xFF000000;
	}

	/** Pure helper: returns true when the player is in the same dimension and within {@code clearRadius} blocks. */
	public static boolean shouldAutoClear(double px, double py, double pz, String currentDim, Marker marker, double clearRadius) {
		if (marker == null || currentDim == null || !currentDim.equals(marker.dimensionId())) {
			return false;
		}
		double dx = px - marker.x();
		double dy = py - marker.y();
		double dz = pz - marker.z();
		return dx * dx + dy * dy + dz * dz <= clearRadius * clearRadius;
	}

	/** Pure helper: formats coordinates and friendly dimension name for the death notification. */
	public static String formatCoordinates(Marker marker) {
		if (marker == null) {
			return "";
		}
		int ix = (int) Math.floor(marker.x());
		int iy = (int) Math.floor(marker.y());
		int iz = (int) Math.floor(marker.z());
		return "X: " + ix + ", Y: " + iy + ", Z: " + iz + " (" + dimensionLabel(marker.dimensionId()) + ")";
	}

	public static String dimensionLabel(String dimId) {
		if (dimId == null || dimId.isBlank()) {
			return "Unknown";
		}
		return switch (dimId) {
			case "minecraft:overworld" -> "Overworld";
			case "minecraft:the_nether" -> "Nether";
			case "minecraft:the_end" -> "End";
			default -> {
				int colon = dimId.indexOf(':');
				yield colon >= 0 && colon + 1 < dimId.length() ? dimId.substring(colon + 1) : dimId;
			}
		};
	}

	@Override
	protected void onDisable() {
		marker = null;
		wasDead = false;
	}
}
