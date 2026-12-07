package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.angelicleader.visual.VisualClient;
import dev.angelicleader.visual.gui.Theme;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Depth-tested Pulse-styled 3D entity hitboxes with eye-height band and look-vector line,
 * rendered purely with {@link RenderTypes#debugQuads()} so line thickness and colors match on both Vulkan and OpenGL.
 */
public class CustomHitboxes extends Module {
	private static final int FALLBACK_ACCENT = 0xFF8E7DFF;
	private static final int EYE_LINE_COLOR = 0xFFFF5A6E;
	private static final int LOOK_VECTOR_COLOR = 0xFF5AC8FA;

	public enum EntityKind {
		PLAYER, HOSTILE, PASSIVE, ITEM, OTHER
	}

	public final BoolSetting players = add(new BoolSetting("Players", true));
	public final BoolSetting showSelf = add(new BoolSetting("Show Self", false).visibleWhen(players::isEnabled));
	public final BoolSetting hostiles = add(new BoolSetting("Hostiles", true));
	public final BoolSetting passives = add(new BoolSetting("Passives", true));
	public final BoolSetting items = add(new BoolSetting("Items", false));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 85, 10, 100, 5, "%"));
	public final NumberSetting lineThickness = add(new NumberSetting("Line Thickness", 1.5, 0.5, 4.0, 0.25));
	public final BoolSetting subtleFill = add(new BoolSetting("Subtle Fill", true));
	public final NumberSetting fillOpacity = add(new NumberSetting("Fill Opacity", 12, 5, 45, 5, "%")
			.visibleWhen(subtleFill::isEnabled));
	public final BoolSetting showEyeLine = add(new BoolSetting("Show Eye Line", true));
	public final ColorSetting eyeLineColor = add(new ColorSetting("Eye Line Color", EYE_LINE_COLOR)
			.visibleWhen(showEyeLine::isEnabled));
	public final BoolSetting showLookVector = add(new BoolSetting("Show Look Vector", true));
	public final NumberSetting lookLength = add(new NumberSetting("Look Length", 2.0, 0.5, 6.0, 0.25, "m")
			.visibleWhen(showLookVector::isEnabled));
	public final ColorSetting lookVectorColor = add(new ColorSetting("Look Line Color", LOOK_VECTOR_COLOR)
			.visibleWhen(showLookVector::isEnabled));
	public final BoolSetting showVelocity = add(new BoolSetting("Show Velocity", false));
	public final ColorSetting velocityColor = add(new ColorSetting("Velocity Color", 0xFFFFD166)
			.visibleWhen(showVelocity::isEnabled));
	public final BoolSetting showInvisible = add(new BoolSetting("Show Invisible", false));
	public final BoolSetting distanceFade = add(new BoolSetting("Distance Fade", false));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting playerColor = add(new ColorSetting("Player Color", 0xFFB48CFF)
			.visibleWhen(() -> players.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting hostileColor = add(new ColorSetting("Hostile Color", 0xFFFF5A6E)
			.visibleWhen(hostiles::isEnabled));
	public final ColorSetting passiveColor = add(new ColorSetting("Passive Color", 0xFF5BD08A)
			.visibleWhen(passives::isEnabled));
	public final ColorSetting itemColor = add(new ColorSetting("Item Color", 0xFF5AC8FA)
			.visibleWhen(items::isEnabled));
	public final NumberSetting range = add(new NumberSetting("Range", 64, 16, 160, 8));

	public CustomHitboxes() {
		super("Custom Hitboxes", "Depth-tested 3D entity hitboxes with eye and look lines", Category.VISUALS);
	}

	public static EntityKind classify(Entity entity) {
		if (entity instanceof Player) {
			return EntityKind.PLAYER;
		}
		if (entity instanceof Enemy) {
			return EntityKind.HOSTILE;
		}
		if (entity instanceof LivingEntity) {
			return EntityKind.PASSIVE;
		}
		if (entity instanceof ItemEntity) {
			return EntityKind.ITEM;
		}
		return EntityKind.OTHER;
	}

	public boolean isKindEnabled(EntityKind kind) {
		return switch (kind) {
			case PLAYER -> players.isEnabled();
			case HOSTILE -> hostiles.isEnabled();
			case PASSIVE -> passives.isEnabled();
			case ITEM -> items.isEnabled();
			case OTHER -> false;
		};
	}

	public int colorFor(EntityKind kind) {
		return switch (kind) {
			case PLAYER -> useAccent.isEnabled() ? resolveAccent() | 0xFF000000 : playerColor.argb() | 0xFF000000;
			case HOSTILE -> hostileColor.argb() | 0xFF000000;
			case PASSIVE -> passiveColor.argb() | 0xFF000000;
			case ITEM -> itemColor.argb() | 0xFF000000;
			case OTHER -> 0xFFFFFFFF;
		};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || camera == null) {
			return;
		}
		Vec3 cam = camera.pos;
		float partial = camera.cameraEntityPartialTicks;
		double maxDist = range.get();
		double maxDistSq = maxDist * maxDist;
		float alpha = opacity.floatValue() / 100.0f;
		float fillAlpha = fillOpacity.floatValue() / 100.0f;
		float halfThick = 0.0055f * lineThickness.floatValue();
		boolean drawFill = subtleFill.isEnabled();
		boolean drawEye = showEyeLine.isEnabled();
		boolean drawLook = showLookVector.isEnabled();
		boolean drawVel = showVelocity.isEnabled();
		boolean includeInvis = showInvisible.isEnabled();
		boolean fadeByDist = distanceFade.isEnabled();
		double lookLen = lookLength.get();
		int eyeRgb = eyeLineColor.argb() | 0xFF000000;
		int lookRgb = lookVectorColor.argb() | 0xFF000000;
		int velRgb = velocityColor.argb() | 0xFF000000;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Entity entity : level.entitiesForRendering()) {
				if (entity.isInvisible() && !includeInvis) {
					continue;
				}
				if (entity == mc.player && (camera.isFirstPerson || !showSelf.isEnabled())) {
					continue;
				}
				EntityKind kind = classify(entity);
				if (!isKindEnabled(kind)) {
					continue;
				}
				Vec3 lerpPos = entity.getPosition(partial);
				double distSq = lerpPos.distanceToSqr(cam);
				if (distSq > maxDistSq) {
					continue;
				}
				float distMul = fadeByDist ? Math.max(0.15f, 1.0f - (float) (Math.sqrt(distSq) / Math.max(1.0, maxDist))) : 1.0f;
				float entityAlpha = alpha * distMul;
				Vec3 delta = lerpPos.subtract(entity.position());
				AABB box = entity.getBoundingBox().move(delta).move(-cam.x, -cam.y, -cam.z);
				int base = colorFor(kind);
				int lineCol = WorldGeometry.withAlpha(base, entityAlpha);
				if (drawFill) {
					WorldGeometry.box(pose, buf, box, WorldGeometry.withAlpha(base, fillAlpha * entityAlpha));
				}
				drawWireBox(pose, buf, box, halfThick, lineCol);

				if (drawVel) {
					Vec3 vel = entity.getDeltaMovement();
					if (vel.lengthSqr() > 1.0E-4) {
						Vec3 center = box.getCenter();
						Vec3 end = center.add(vel.scale(4.0));
						drawBeam(pose, buf, center, end, halfThick * 0.85f, WorldGeometry.withAlpha(velRgb, entityAlpha));
					}
				}

				if (entity instanceof LivingEntity) {
					if (drawEye) {
						double eyeY = box.minY + entity.getEyeHeight();
						int eyeCol = WorldGeometry.withAlpha(eyeRgb, entityAlpha);
						drawHorizontalRing(pose, buf, box.minX - 0.004, box.maxX + 0.004, eyeY,
								box.minZ - 0.004, box.maxZ + 0.004, halfThick * 0.9f, eyeCol);
					}
					if (drawLook) {
						Vec3 eye = entity.getEyePosition(partial).subtract(cam);
						Vec3 end = eye.add(entity.getViewVector(partial).scale(lookLen));
						int lookCol = WorldGeometry.withAlpha(lookRgb, entityAlpha);
						drawBeam(pose, buf, eye, end, halfThick * 0.9f, lookCol);
					}
				}
			}
		});
	}

	private static void drawWireBox(PoseStack.Pose pose, VertexConsumer buf, AABB b, float t, int color) {
		drawHorizontalRing(pose, buf, b.minX, b.maxX, b.minY, b.minZ, b.maxZ, t, color);
		drawHorizontalRing(pose, buf, b.minX, b.maxX, b.maxY, b.minZ, b.maxZ, t, color);
		// 4 vertical edges
		WorldGeometry.box(pose, buf, new AABB(b.minX - t, b.minY, b.minZ - t, b.minX + t, b.maxY, b.minZ + t), color);
		WorldGeometry.box(pose, buf, new AABB(b.maxX - t, b.minY, b.minZ - t, b.maxX + t, b.maxY, b.minZ + t), color);
		WorldGeometry.box(pose, buf, new AABB(b.minX - t, b.minY, b.maxZ - t, b.minX + t, b.maxY, b.maxZ + t), color);
		WorldGeometry.box(pose, buf, new AABB(b.maxX - t, b.minY, b.maxZ - t, b.maxX + t, b.maxY, b.maxZ + t), color);
	}

	private static void drawHorizontalRing(PoseStack.Pose pose, VertexConsumer buf,
			double x0, double x1, double y, double z0, double z1, float t, int color) {
		WorldGeometry.box(pose, buf, new AABB(x0 - t, y - t, z0 - t, x1 + t, y + t, z0 + t), color);
		WorldGeometry.box(pose, buf, new AABB(x0 - t, y - t, z1 - t, x1 + t, y + t, z1 + t), color);
		WorldGeometry.box(pose, buf, new AABB(x0 - t, y - t, z0 - t, x0 + t, y + t, z1 + t), color);
		WorldGeometry.box(pose, buf, new AABB(x1 - t, y - t, z0 - t, x1 + t, y + t, z1 + t), color);
	}

	/** Draws a crossed-ribbon 3D line segment between {@code start} and {@code end} using debugQuads. */
	private static void drawBeam(PoseStack.Pose pose, VertexConsumer buf, Vec3 start, Vec3 end, float halfWidth, int color) {
		Vec3 dir = end.subtract(start);
		double len = dir.length();
		if (len < 1.0E-5) {
			return;
		}
		Vec3 unit = dir.scale(1.0 / len);
		Vec3 ref = Math.abs(unit.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
		Vec3 sideA = unit.cross(ref).normalize().scale(halfWidth);
		Vec3 sideB = unit.cross(sideA).normalize().scale(halfWidth);
		emitRibbon(pose, buf, start, end, sideA, color);
		emitRibbon(pose, buf, start, end, sideB, color);
	}

	private static void emitRibbon(PoseStack.Pose pose, VertexConsumer buf, Vec3 start, Vec3 end, Vec3 offset, int color) {
		float[] a = {(float) (start.x - offset.x), (float) (start.y - offset.y), (float) (start.z - offset.z)};
		float[] b = {(float) (start.x + offset.x), (float) (start.y + offset.y), (float) (start.z + offset.z)};
		float[] c = {(float) (end.x + offset.x), (float) (end.y + offset.y), (float) (end.z + offset.z)};
		float[] d = {(float) (end.x - offset.x), (float) (end.y - offset.y), (float) (end.z - offset.z)};
		WorldGeometry.quad(pose, buf, a, b, c, d, color, color, color, color);
	}

	private static int resolveAccent() {
		return VisualClient.get() != null ? Theme.accent() : FALLBACK_ACCENT;
	}
}
