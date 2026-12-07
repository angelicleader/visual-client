package dev.angelicleader.visual.modules.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.setting.BindSetting;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Client-side in-world 3D glowing beacon pillars with rotating top diamond markers at saved positions
 * for the current dimension, persisted to JSON with quick ClickGUI actions and optional hotkeys.
 */
public class Waypoints extends Module {
	public record Waypoint(String name, double x, double y, double z, String dimension, int color) {
		public double distanceToSqr(double px, double py, double pz) {
			double dx = x - px;
			double dy = y - py;
			double dz = z - pz;
			return dx * dx + dy * dy + dz * dz;
		}
	}

	public final NumberSetting beamHeight = add(new NumberSetting("Beam Height", 64, 12, 160, 4));
	public final NumberSetting beamWidth = add(new NumberSetting("Width", 0.35, 0.1, 1.0, 0.05));
	public final NumberSetting maxDistance = add(new NumberSetting("Max Distance", 512, 64, 1536, 32, "m"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 65, 10, 100, 5, "%"));
	public final NumberSetting pulseSpeed = add(new NumberSetting("Pulse Speed", 1.0, 0.0, 3.0, 0.1));
	public final BoolSetting showGroundRing = add(new BoolSetting("Ground Ring", true));
	public final BoolSetting showDiamonds = add(new BoolSetting("Floating Diamonds", true));
	public final NumberSetting markerScale = add(new NumberSetting("Marker Size", 1.0, 0.4, 2.5, 0.1).visibleWhen(() -> showDiamonds.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFB48CFF).visibleWhen(() -> !useAccent.isEnabled()));
	public final BoolSetting addHereAction = add(new BoolSetting("Add Waypoint Here", false));
	public final BoolSetting removeNearestAction = add(new BoolSetting("Remove Nearest", false));
	public final BindSetting addKey = add(new BindSetting("Add Key", BindSetting.NONE));
	public final BindSetting removeKey = add(new BindSetting("Remove Key", BindSetting.NONE));

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final List<Waypoint> waypoints = new ArrayList<>();
	private boolean loaded;
	private boolean addKeyWasDown;
	private boolean removeKeyWasDown;

	public Waypoints() {
		super("Waypoints", "3D glowing beacon pillars and diamond markers at saved spots", Category.VISUALS);
		addHereAction.onChange(v -> {
			if (!v) {
				return;
			}
			addHereAction.set(false);
			if (VisualClient.get() != null) {
				addAtCurrentPosition();
			}
		});
		removeNearestAction.onChange(v -> {
			if (!v) {
				return;
			}
			removeNearestAction.set(false);
			if (VisualClient.get() != null) {
				removeNearestAtCurrentPosition();
			}
		});
	}

	@Override
	protected void onEnable() {
		ensureLoaded();
	}

	@Override
	public void onTick() {
		ensureLoaded();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
			addKeyWasDown = false;
			removeKeyWasDown = false;
			return;
		}
		int ak = addKey.key();
		if (ak > 0) {
			boolean down = InputConstants.isKeyDown(ak);
			if (down && !addKeyWasDown) {
				addAtCurrentPosition();
			}
			addKeyWasDown = down;
		} else {
			addKeyWasDown = false;
		}

		int rk = removeKey.key();
		if (rk > 0) {
			boolean down = InputConstants.isKeyDown(rk);
			if (down && !removeKeyWasDown) {
				removeNearestAtCurrentPosition();
			}
			removeKeyWasDown = down;
		} else {
			removeKeyWasDown = false;
		}
	}

	public void ensureLoaded() {
		if (loaded || VisualClient.get() == null) {
			return;
		}
		loaded = true;
		loadFrom(defaultFile());
	}

	private static Path defaultFile() {
		return VisualClient.configDir().resolve("waypoints.json");
	}

	/** Adds a waypoint at the player's current position and dimension, saves JSON, and pushes a notification. */
	public void addAtCurrentPosition() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			return;
		}
		ensureLoaded();
		String dim = level.dimension().identifier().toString();
		double x = Math.floor(p.getX()) + 0.5;
		double y = Math.floor(p.getY());
		double z = Math.floor(p.getZ()) + 0.5;
		int col = FxGeometry.resolveColor(useAccent.isEnabled(), color.argb());
		String name = "Waypoint #" + (waypoints.size() + 1);
		addWaypoint(new Waypoint(name, x, y, z, dim, col));
		saveDefault();
		notifyPulse("Waypoints", String.format("Saved %s at %d, %d, %d", name, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)),
				Notification.Type.SUCCESS);
	}

	/** Removes the nearest waypoint in the player's current dimension, saves JSON, and pushes a notification. */
	public void removeNearestAtCurrentPosition() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			return;
		}
		ensureLoaded();
		String dim = level.dimension().identifier().toString();
		Waypoint removed = removeNearest(p.getX(), p.getY(), p.getZ(), dim, Double.POSITIVE_INFINITY);
		if (removed != null) {
			saveDefault();
			notifyPulse("Waypoints", "Removed " + removed.name(), Notification.Type.INFO);
		} else {
			notifyPulse("Waypoints", "No waypoints in this dimension", Notification.Type.WARNING);
		}
	}

	private static void notifyPulse(String title, String message, Notification.Type type) {
		VisualClient vc = VisualClient.get();
		if (vc != null) {
			vc.notifications().push(title, message, type, 2800);
		}
	}

	private void saveDefault() {
		if (VisualClient.get() == null) {
			return;
		}
		try {
			saveTo(defaultFile());
		} catch (IOException e) {
			VisualClient.LOGGER.warn("[Visual] Could not save waypoints", e);
		}
	}

	// ---- Pure-Java storage & query API ----

	public void addWaypoint(Waypoint wp) {
		waypoints.add(Objects.requireNonNull(wp));
	}

	public List<Waypoint> getAllWaypoints() {
		return Collections.unmodifiableList(waypoints);
	}

	public List<Waypoint> waypointsForDimension(String dimension) {
		List<Waypoint> out = new ArrayList<>();
		for (Waypoint wp : waypoints) {
			if (Objects.equals(wp.dimension(), dimension)) {
				out.add(wp);
			}
		}
		return out;
	}

	/** Finds and removes the nearest waypoint in {@code dimension} within {@code maxDistance}. Returns null if none. */
	public Waypoint removeNearest(double x, double y, double z, String dimension, double maxDistance) {
		int bestIdx = findNearestIndex(waypoints, x, y, z, dimension, maxDistance);
		if (bestIdx < 0) {
			return null;
		}
		return waypoints.remove(bestIdx);
	}

	/** Pure-Java nearest waypoint search filtered by dimension and optional distance limit. */
	public static int findNearestIndex(List<Waypoint> list, double x, double y, double z, String dimension, double maxDistance) {
		double bestDistSq = Double.isFinite(maxDistance) ? maxDistance * maxDistance : Double.POSITIVE_INFINITY;
		int bestIdx = -1;
		for (int i = 0; i < list.size(); i++) {
			Waypoint wp = list.get(i);
			if (!Objects.equals(wp.dimension(), dimension)) {
				continue;
			}
			double dSq = wp.distanceToSqr(x, y, z);
			if (dSq <= bestDistSq) {
				bestDistSq = dSq;
				bestIdx = i;
			}
		}
		return bestIdx;
	}

	public void clearAll() {
		waypoints.clear();
	}

	public void saveTo(Path file) throws IOException {
		Path parent = file.toAbsolutePath().getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		JsonArray arr = new JsonArray();
		for (Waypoint wp : waypoints) {
			JsonObject obj = new JsonObject();
			obj.addProperty("name", wp.name());
			obj.addProperty("x", wp.x());
			obj.addProperty("y", wp.y());
			obj.addProperty("z", wp.z());
			obj.addProperty("dimension", wp.dimension());
			obj.addProperty("color", ColorSetting.toHex(wp.color()));
			arr.add(obj);
		}
		Files.writeString(file, GSON.toJson(arr), StandardCharsets.UTF_8);
	}

	public boolean loadFrom(Path file) {
		if (!Files.isRegularFile(file)) {
			return false;
		}
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!parsed.isJsonArray()) {
				return false;
			}
			waypoints.clear();
			for (JsonElement el : parsed.getAsJsonArray()) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject o = el.getAsJsonObject();
				if (!o.has("x") || !o.has("y") || !o.has("z") || !o.has("dimension")) {
					continue;
				}
				String name = o.has("name") ? o.get("name").getAsString() : "Waypoint";
				double x = o.get("x").getAsDouble();
				double y = o.get("y").getAsDouble();
				double z = o.get("z").getAsDouble();
				String dim = o.get("dimension").getAsString();
				Integer parsedCol = o.has("color") ? ColorSetting.parseHex(o.get("color").getAsString()) : null;
				int col = parsedCol != null ? parsedCol : 0xFFB48CFF;
				waypoints.add(new Waypoint(name, x, y, z, dim, col));
			}
			return true;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			return;
		}
		ensureLoaded();
		String dim = level.dimension().identifier().toString();
		List<Waypoint> active = waypointsForDimension(dim);
		if (active.isEmpty()) {
			return;
		}

		Vec3 cam = camera.pos;
		float h = beamHeight.floatValue();
		float baseW = beamWidth.floatValue();
		double maxDist = maxDistance.get();
		double maxDistSq = maxDist * maxDist;
		float alpha = opacity.floatValue() / 100f;
		float pSpeed = pulseSpeed.floatValue();
		boolean drawRing = showGroundRing.isEnabled();
		boolean drawDiamonds = showDiamonds.isEnabled();
		float mScale = markerScale.floatValue();
		boolean globalAccent = useAccent.isEnabled();
		int overrideCol = FxGeometry.resolveColor(globalAccent, color.argb());
		double timeSec = (System.currentTimeMillis() % 120_000L) / 1000.0;
		float spin = (float) (timeSec * 1.9 * pSpeed);
		float bob = pSpeed > 0f ? Mth.sin((float) (timeSec * 2.8 * pSpeed)) * 0.22f : 0f;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (int idx = 0; idx < active.size(); idx++) {
				Waypoint wp = active.get(idx);
				double distSq = wp.distanceToSqr(cam.x, cam.y, cam.z);
				if (distSq > maxDistSq) {
					continue;
				}
				float dist = (float) Math.sqrt(distSq);
				// Subtle distance compensation so distant beacons stay legible without bloating up close
				float distScale = 1f + Math.min(2.2f, dist / 90f);
				float rCore = baseW * 0.42f * distScale;
				float rAura = baseW * 0.95f * distScale;

				float wx = (float) (wp.x() - cam.x);
				float wy = (float) (wp.y() - cam.y);
				float wz = (float) (wp.z() - cam.z);

				int baseCol = globalAccent ? overrideCol : (wp.color() | 0xFF000000);
				int brightCol = WorldGeometry.lerpColor(baseCol, 0xFFFFFFFF, 0.45f);

				// Inner glowing core pillar
				FxGeometry.verticalCylinder(pose, buf, wx, wy, wz, rCore, rCore * 0.65f, h, 14,
						WorldGeometry.withAlpha(brightCol, alpha * 0.78f),
						WorldGeometry.withAlpha(baseCol, 0.0f));
				// Wider translucent outer halo beam
				FxGeometry.verticalCylinder(pose, buf, wx, wy, wz, rAura, rAura * 0.85f, h * 0.92f, 14,
						WorldGeometry.withAlpha(baseCol, alpha * 0.28f),
						WorldGeometry.withAlpha(baseCol, 0.0f));

				// Optional ground pulse ring at waypoint feet
				if (drawRing) {
					float pulse = pSpeed > 0f ? (0.85f + 0.2f * Mth.sin((float) (timeSec * 3.0 * pSpeed + idx))) : 1.0f;
					FxGeometry.ring(pose, buf, wx, wy + 0.04f, wz,
							rAura * 0.9f * pulse, rAura * 1.75f * pulse, 24,
							WorldGeometry.withAlpha(brightCol, alpha * 0.75f),
							WorldGeometry.withAlpha(baseCol, 0.0f));
				}

				// Optional rotating floating diamond markers
				if (drawDiamonds) {
					float markerSize = Math.max(0.28f, baseW * 0.95f) * mScale * (1f + Math.min(1.4f, dist / 100f));
					int topCol = WorldGeometry.withAlpha(brightCol, Math.min(1f, alpha * 1.1f));
					int botCol = WorldGeometry.withAlpha(baseCol, alpha * 0.85f);
					FxGeometry.diamond(pose, buf, wx, wy + 2.3f + bob, wz, markerSize, spin + idx, topCol, botCol);
					FxGeometry.diamond(pose, buf, wx, wy + Math.min(h, 18f) + bob * 1.5f, wz,
							markerSize * 1.15f, -spin * 0.8f + idx, topCol, botCol);
				}
			}
		});
	}
}
