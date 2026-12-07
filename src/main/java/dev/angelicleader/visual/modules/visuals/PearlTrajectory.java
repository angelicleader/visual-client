package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Predicts and renders a smooth 3D glowing trajectory ribbon and landing target ring
 * when holding a throwable (Ender Pearl, Snowball, Egg, Splash/Lingering Potion) or drawing a Bow, Crossbow, or Trident.
 */
public class PearlTrajectory extends Module {
	public final NumberSetting width = add(new NumberSetting("Width", 0.05, 0.02, 0.15, 0.01));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting showLandingRing = add(new BoolSetting("Show Landing Ring", true));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFF5AC8FA).visibleWhen(() -> !useAccent.isEnabled()));

	private static final int MAX_STEPS = 160;

	/** Ballistic parameters for a supported vanilla projectile. */
	public record ProjectileSpec(double speed, double gravity, double airDrag, double waterDrag, float pitchOffsetDeg) {
		public static final ProjectileSpec THROWABLE = new ProjectileSpec(1.5, 0.03, 0.99, 0.80, 0f);
		public static final ProjectileSpec POTION = new ProjectileSpec(0.5, 0.05, 0.99, 0.80, -20f);
		public static final ProjectileSpec CROSSBOW = new ProjectileSpec(3.15, 0.05, 0.99, 0.60, 0f);
		public static final ProjectileSpec TRIDENT = new ProjectileSpec(2.5, 0.05, 0.99, 0.99, 0f);

		public static ProjectileSpec bow(float power) {
			return new ProjectileSpec(Math.max(0.1, power) * 3.0, 0.05, 0.99, 0.60, 0f);
		}
	}

	/** Immutable position + velocity snapshot for pure-Java trajectory stepping. */
	public record SimState(double x, double y, double z, double vx, double vy, double vz) {
		public Vec3 pos() {
			return new Vec3(x, y, z);
		}
	}

	public PearlTrajectory() {
		super("Trajectory", "Predicts the arc and landing spot of throwables and bows", Category.VISUALS);
	}

	/** Vanilla bow draw power curve {@code [0, 1]} for a given number of ticks held. */
	public static float bowPowerForTicks(int useTicks) {
		float f = Math.max(0, useTicks) / 20f;
		f = (f * f + f * 2f) / 3f;
		return Math.min(1f, f);
	}

	/** Computes initial projectile spawn position and velocity matching vanilla {@code shootFromRotation}. */
	public static SimState initialState(double eyeX, double eyeY, double eyeZ,
			float yRotDeg, float xRotDeg, ProjectileSpec spec,
			double playerVx, double playerVy, double playerVz, boolean onGround) {
		double yRad = Math.toRadians(yRotDeg);
		double xRad = Math.toRadians(xRotDeg);
		double pitchRad = Math.toRadians(xRotDeg + spec.pitchOffsetDeg());

		double dx = -Math.sin(yRad) * Math.cos(xRad);
		double dy = -Math.sin(pitchRad);
		double dz = Math.cos(yRad) * Math.cos(xRad);
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len > 1.0E-7) {
			dx /= len;
			dy /= len;
			dz /= len;
		}

		// Spawn slightly below eye line like vanilla throwables/arrows
		double sx = eyeX - Math.cos(yRad) * 0.14;
		double sy = eyeY - 0.10;
		double sz = eyeZ - Math.sin(yRad) * 0.14;

		double vx = dx * spec.speed() + playerVx;
		double vy = dy * spec.speed() + (onGround ? 0.0 : playerVy);
		double vz = dz * spec.speed() + playerVz;
		return new SimState(sx, sy, sz, vx, vy, vz);
	}

	/** Advances a projectile simulation state by one game tick (20 Hz). */
	public static SimState advance(SimState s, ProjectileSpec spec, boolean inWater) {
		double nx = s.x() + s.vx();
		double ny = s.y() + s.vy();
		double nz = s.z() + s.vz();
		double drag = inWater ? spec.waterDrag() : spec.airDrag();
		double nvx = s.vx() * drag;
		double nvy = s.vy() * drag - spec.gravity();
		double nvz = s.vz() * drag;
		return new SimState(nx, ny, nz, nvx, nvy, nvz);
	}

	/** Builds an orthonormal tangent basis {@code {ux, uy, uz, vx, vy, vz}} perpendicular to a block face direction. */
	public static float[] faceTangentBasis(Direction dir) {
		if (dir == Direction.UP || dir == Direction.DOWN) {
			return new float[]{1f, 0f, 0f, 0f, 0f, 1f};
		}
		if (dir == Direction.NORTH || dir == Direction.SOUTH) {
			return new float[]{1f, 0f, 0f, 0f, 1f, 0f};
		}
		return new float[]{0f, 1f, 0f, 0f, 0f, 1f};
	}

	private static ProjectileSpec resolveActiveProjectile(LocalPlayer p, float partialTicks) {
		if (p.isUsingItem()) {
			ItemStack use = p.getUseItem();
			Item item = use.getItem();
			if (item instanceof BowItem) {
				int used = Math.max(1, Math.round(p.getTicksUsingItem(partialTicks)));
				float power = bowPowerForTicks(used);
				return power >= 0.1f ? ProjectileSpec.bow(power) : null;
			}
			if (item instanceof TridentItem) {
				return ProjectileSpec.TRIDENT;
			}
			if (item instanceof CrossbowItem) {
				return ProjectileSpec.CROSSBOW;
			}
		}

		ProjectileSpec main = resolveHeldStack(p.getMainHandItem());
		if (main != null) {
			return main;
		}
		return resolveHeldStack(p.getOffhandItem());
	}

	private static ProjectileSpec resolveHeldStack(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return null;
		}
		Item item = stack.getItem();
		if (item instanceof EnderpearlItem || item instanceof SnowballItem || item instanceof EggItem) {
			return ProjectileSpec.THROWABLE;
		}
		if (item instanceof ThrowablePotionItem) {
			return ProjectileSpec.POTION;
		}
		if (item instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
			return ProjectileSpec.CROSSBOW;
		}
		return null;
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			return;
		}

		float pt = camera.cameraEntityPartialTicks;
		ProjectileSpec spec = resolveActiveProjectile(p, pt);
		if (spec == null) {
			return;
		}

		Vec3 eye = p.getEyePosition(pt);
		Vec3 playerVel = p.getDeltaMovement();
		SimState state = initialState(eye.x, eye.y, eye.z,
				p.getYRot(pt), p.getXRot(pt), spec,
				playerVel.x, playerVel.y, playerVel.z, p.onGround());

		List<Vec3> points = new ArrayList<>(64);
		points.add(state.pos());
		Vec3 hitPos = null;
		Direction hitFace = Direction.UP;

		for (int i = 0; i < MAX_STEPS; i++) {
			Vec3 prev = state.pos();
			BlockPos bp = BlockPos.containing(prev.x, prev.y, prev.z);
			boolean inWater = !level.getBlockState(bp).getFluidState().isEmpty();
			SimState next = advance(state, spec, inWater);
			Vec3 nextPos = next.pos();

			BlockHitResult hit = level.clip(new ClipContext(prev, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
			if (hit.getType() != HitResult.Type.MISS) {
				hitPos = hit.getLocation();
				hitFace = hit.getDirection();
				points.add(hitPos);
				break;
			}
			points.add(nextPos);
			state = next;
			if (nextPos.y < level.getMinY() - 16) {
				break;
			}
		}

		if (points.size() < 2) {
			return;
		}

		Vec3 cam = camera.pos;
		float halfW = width.floatValue() * 0.5f;
		float alpha = opacity.floatValue() / 100f;
		int c1 = Visual3dGeo.resolveColor(useAccent.isEnabled(), color.argb());
		int c2 = Visual3dGeo.brighten(c1, 0.45f);
		boolean landing = showLandingRing.isEnabled() && hitPos != null;
		Vec3 finalHitPos = hitPos;
		Direction finalHitFace = hitFace;
		Vector3f camRight = Visual3dGeo.cameraRight(camera);
		Vector3f camUp = Visual3dGeo.cameraUp(camera);
		double timeSec = System.currentTimeMillis() / 1000.0;

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			int n = points.size();
			for (int i = 0; i < n - 1; i++) {
				Vec3 a = points.get(i);
				Vec3 b = points.get(i + 1);
				float t0 = i / (float) (n - 1);
				float t1 = (i + 1) / (float) (n - 1);

				// Fade in cleanly right next to the camera so first-person aim stays unobstructed
				float startFade0 = Math.min(1f, i / 2.5f);
				float startFade1 = Math.min(1f, (i + 1) / 2.5f);
				int colA = WorldGeometry.withAlpha(Visual3dGeo.waveGradient(c1, c2, t0 - (float) (timeSec * 0.6)), alpha * startFade0);
				int colB = WorldGeometry.withAlpha(Visual3dGeo.waveGradient(c1, c2, t1 - (float) (timeSec * 0.6)), alpha * startFade1);

				Visual3dGeo.cameraRibbonSegment(pose, buf,
						(float) (a.x - cam.x), (float) (a.y - cam.y), (float) (a.z - cam.z),
						(float) (b.x - cam.x), (float) (b.y - cam.y), (float) (b.z - cam.z),
						halfW, halfW, colA, colB, 2.3f);
			}

			if (landing) {
				float nx = finalHitFace.getStepX();
				float ny = finalHitFace.getStepY();
				float nz = finalHitFace.getStepZ();
				float ox = (float) (finalHitPos.x - cam.x) + nx * 0.018f;
				float oy = (float) (finalHitPos.y - cam.y) + ny * 0.018f;
				float oz = (float) (finalHitPos.z - cam.z) + nz * 0.018f;
				float[] basis = faceTangentBasis(finalHitFace);
				float pulse = 0.88f + 0.12f * (float) Math.sin(timeSec * 5.0);
				float phase = (float) ((timeSec * 0.5) % 1.0);

				Visual3dGeo.glowRing(pose, buf, ox, oy, oz,
						basis[0], basis[1], basis[2], basis[3], basis[4], basis[5],
						0.36f * pulse, 0.028f, 0.075f, 36, c1, c2, phase, alpha);
				Visual3dGeo.glowRing(pose, buf, ox, oy, oz,
						basis[0], basis[1], basis[2], basis[3], basis[4], basis[5],
						0.17f, 0.018f, 0.045f, 24, c2, c1, -phase * 1.4f, alpha * 0.85f);
				Visual3dGeo.glowOrb(pose, buf, ox, oy, oz, camRight, camUp, 0.11f * pulse, c2, alpha * 0.8f, 10);
			}
		});
	}
}
