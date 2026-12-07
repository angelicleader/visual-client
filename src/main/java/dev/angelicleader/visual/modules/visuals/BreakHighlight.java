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
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Animated 3D glowing wireframe box and translucent fill around the block currently being mined,
 * scaling cleanly with mining progress and shifting smoothly from accent to green.
 */
public class BreakHighlight extends Module {
	public final ModeSetting animation = add(new ModeSetting("Animation", "Expand", "Expand", "Shrink", "Rise", "Static"));
	public final BoolSetting showFill = add(new BoolSetting("Show Fill", true));
	public final NumberSetting fillOpacity = add(new NumberSetting("Fill Opacity", 35, 5, 80, 5, "%").visibleWhen(() -> showFill.isEnabled()));
	public final BoolSetting showOutline = add(new BoolSetting("Show Outline", true));
	public final NumberSetting outlineOpacity = add(new NumberSetting("Outline Opacity", 90, 15, 100, 5, "%").visibleWhen(() -> showOutline.isEnabled()));
	public final NumberSetting lineWidth = add(new NumberSetting("Line Width", 0.012, 0.004, 0.030, 0.002).visibleWhen(() -> showOutline.isEnabled()));
	public final NumberSetting fadeDuration = add(new NumberSetting("Fade Out", 160, 0, 500, 20, "ms"));
	public final BoolSetting pulse = add(new BoolSetting("Pulse Glow", false));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Start Accent", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting startColor = add(new ColorSetting("Start Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting endColor = add(new ColorSetting("Finish Color", 0xFF4DE08A).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting outerFrame = add(new BoolSetting("Outer Frame", true).visibleWhen(() -> !animation.is("Static")));

	private BlockPos activePos;
	private AABB cachedBounds = new AABB(0, 0, 0, 1, 1, 1);
	private float prevProgress;
	private float currentProgress;
	private boolean miningNow;
	private long fadeStartMs;

	public BreakHighlight() {
		super("Break Highlight", "Animated progress highlight on the block you mine", Category.VISUALS);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		MultiPlayerGameMode gm = mc.gameMode;
		if (player == null || level == null || gm == null) {
			resetMiningState();
			return;
		}

		boolean destroying = gm.isDestroying();
		BlockPos hitPos = null;
		if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
			hitPos = bhr.getBlockPos();
		}

		if (destroying && hitPos != null) {
			BlockState state = level.getBlockState(hitPos);
			if (state.isAir()) {
				finishMining();
				return;
			}
			if (activePos == null || !activePos.equals(hitPos) || !miningNow) {
				activePos = hitPos.immutable();
				prevProgress = 0f;
				currentProgress = 0f;
				miningNow = true;
			} else {
				prevProgress = currentProgress;
			}

			VoxelShape shape = state.getShape(level, hitPos);
			cachedBounds = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();

			float tickDelta = Math.max(0f, state.getDestroyProgress(player, level, hitPos));
			int stage = gm.getDestroyStage();
			currentProgress = advanceProgress(currentProgress, tickDelta, stage);
		} else if (miningNow) {
			finishMining();
		}
	}

	private void finishMining() {
		miningNow = false;
		fadeStartMs = System.currentTimeMillis();
		prevProgress = currentProgress;
	}

	private void resetMiningState() {
		activePos = null;
		miningNow = false;
		prevProgress = 0f;
		currentProgress = 0f;
		fadeStartMs = 0L;
	}

	@Override
	protected void onDisable() {
		resetMiningState();
	}

	/**
	 * Pure-Java progress integrator synchronized with vanilla's 0..9 destroy stage so mining speed buffs
	 * (Haste, Efficiency, water/air penalties) stay tightly locked while still animating smoothly.
	 */
	public static float advanceProgress(float current, float tickDelta, int destroyStage) {
		float next = Math.max(0f, Math.min(1f, current + Math.max(0f, tickDelta)));
		if (destroyStage >= 0) {
			float stageMin = destroyStage / 10f;
			float stageMax = Math.min(1f, (destroyStage + 1) / 10f);
			if (next < stageMin) {
				next = stageMin;
			} else if (next > stageMax + 0.04f) {
				next = stageMax;
			}
		}
		return Math.max(0f, Math.min(1f, next));
	}

	/** Pure-Java animated bounding box for a given block bounds, progress [0..1], and animation mode. */
	public static AABB animatedBox(AABB base, float progress, String mode) {
		float p = Math.max(0f, Math.min(1f, progress));
		float eased = 1f - (float) Math.pow(1f - p, 2.5);
		if ("Static".equalsIgnoreCase(mode)) {
			return base;
		}
		if ("Rise".equalsIgnoreCase(mode)) {
			double top = base.minY + (base.maxY - base.minY) * Math.max(0.06, eased);
			return new AABB(base.minX, base.minY, base.minZ, base.maxX, top, base.maxZ);
		}
		float scale = "Shrink".equalsIgnoreCase(mode)
				? 1.0f - 0.85f * eased
				: 0.15f + 0.85f * eased;
		double cx = (base.minX + base.maxX) * 0.5;
		double cy = (base.minY + base.maxY) * 0.5;
		double cz = (base.minZ + base.maxZ) * 0.5;
		double hx = (base.maxX - base.minX) * 0.5 * scale;
		double hy = (base.maxY - base.minY) * 0.5 * scale;
		double hz = (base.maxZ - base.minZ) * 0.5 * scale;
		return new AABB(cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz);
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (activePos == null) {
			return;
		}
		long fadeMs = fadeDuration.intValue();
		float fade = 1f;
		if (!miningNow) {
			long elapsed = System.currentTimeMillis() - fadeStartMs;
			if (fadeMs <= 0L || elapsed >= fadeMs) {
				activePos = null;
				return;
			}
			fade = 1f - elapsed / (float) fadeMs;
		}

		float prog = miningNow
				? Mth.lerp(camera.cameraEntityPartialTicks, prevProgress, currentProgress)
				: currentProgress;
		AABB animBox = animatedBox(cachedBounds, prog, animation.get()).inflate(0.003);
		AABB fullBox = cachedBounds.inflate(0.004);

		int blended;
		if (rainbow.isEnabled()) {
			float hue = (float) (((System.currentTimeMillis() / 1000.0) * 0.25 * rainbowSpeed.get() + prog * 0.25) % 1.0);
			blended = FxGeometry.rainbow(hue);
		} else {
			int cStart = FxGeometry.resolveColor(useAccent.isEnabled(), startColor.argb());
			int cEnd = endColor.argb() | 0xFF000000;
			blended = WorldGeometry.lerpColor(cStart, cEnd, prog);
		}

		float pulseMul = pulse.isEnabled()
				? (0.78f + 0.22f * Mth.sin((System.currentTimeMillis() % 10_000L) / 1000f * 7.0f))
				: 1.0f;
		float fillA = (fillOpacity.floatValue() / 100f) * fade * pulseMul;
		float lineA = (outlineOpacity.floatValue() / 100f) * fade * pulseMul;
		int fillCol = WorldGeometry.withAlpha(blended, fillA);
		int lineCol = WorldGeometry.withAlpha(WorldGeometry.lerpColor(blended, 0xFFFFFFFF, 0.25f), lineA);
		int frameCol = WorldGeometry.withAlpha(blended, lineA * 0.42f);
		boolean drawFill = showFill.isEnabled();
		boolean drawLine = showOutline.isEnabled();
		float beamW = lineWidth.floatValue();
		boolean drawOuter = outerFrame.isEnabled() && !animation.is("Static");

		Vec3 cam = camera.pos;
		PoseStack ps = new PoseStack();
		ps.translate(activePos.getX() - cam.x, activePos.getY() - cam.y, activePos.getZ() - cam.z);

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			if (drawFill) {
				WorldGeometry.box(pose, buf, animBox, fillCol);
			}
			if (drawLine) {
				FxGeometry.boxWireframe(pose, buf, animBox, beamW, lineCol);
			}
			if (drawOuter) {
				FxGeometry.boxWireframe(pose, buf, fullBox, Math.max(0.004f, beamW * 0.6f), frameCol);
			}
		});
	}
}
