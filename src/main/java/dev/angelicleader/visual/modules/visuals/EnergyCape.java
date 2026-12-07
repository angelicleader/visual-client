package dev.angelicleader.visual.modules.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.angelicleader.visual.module.Category;
import dev.angelicleader.visual.module.Module;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Procedural animated translucent 3D energy/gradient cape flowing behind the player's back,
 * dynamically billowing and trailing with horizontal and vertical movement velocity.
 */
public class EnergyCape extends Module {
	public final NumberSetting length = add(new NumberSetting("Length", 1.15, 0.6, 1.8, 0.05));
	public final NumberSetting width = add(new NumberSetting("Width", 0.56, 0.35, 0.9, 0.02));
	public final NumberSetting flare = add(new NumberSetting("Bottom Flare", 0.22, 0.0, 0.60, 0.02));
	public final NumberSetting waveSpeed = add(new NumberSetting("Wave Speed", 1.4, 0.4, 3.0, 0.1));
	public final NumberSetting waveAmplitude = add(new NumberSetting("Wave Depth", 1.0, 0.0, 2.5, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 70, 10, 100, 5, "%"));
	public final BoolSetting shimmer = add(new BoolSetting("Energy Shimmer", true));
	public final BoolSetting edgeTrim = add(new BoolSetting("Glowing Trim", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting topColor = add(new ColorSetting("Top Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting bottomColor = add(new ColorSetting("Bottom Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", false));

	private static final int ROWS = 12;
	private static final int COLS = 6;

	private double smoothHorizSpeed;
	private double smoothVertVel;
	private double prevX;
	private double prevY;
	private double prevZ;
	private boolean hasPrev;

	public EnergyCape() {
		super("Energy Cape", "Animated translucent 3D energy cape on your back", Category.VISUALS);
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			hasPrev = false;
			smoothHorizSpeed = 0.0;
			smoothVertVel = 0.0;
			return;
		}
		Vec3 pos = p.position();
		if (hasPrev) {
			double dx = pos.x - prevX;
			double dy = pos.y - prevY;
			double dz = pos.z - prevZ;
			double hSpeed = Math.hypot(dx, dz);
			// Smoothly damp velocity so cape billows naturally instead of jittering
			smoothHorizSpeed += (Math.min(0.8, hSpeed) - smoothHorizSpeed) * 0.28;
			smoothVertVel += (Math.max(-0.8, Math.min(0.6, dy)) - smoothVertVel) * 0.25;
		}
		prevX = pos.x;
		prevY = pos.y;
		prevZ = pos.z;
		hasPrev = true;
	}

	@Override
	protected void onDisable() {
		hasPrev = false;
		smoothHorizSpeed = 0.0;
		smoothVertVel = 0.0;
	}

	/**
	 * Pure-Java cape vertex displacement in cape-local coordinates:
	 * returns {@code {backOffset, downOffset}} where {@code backOffset >= 0} trails behind the player
	 * and {@code downOffset >= 0} hangs downward from the shoulders.
	 *
	 * @param rowT normalized distance from shoulder (0) to hem (1)
	 * @param colU normalized horizontal coordinate across width in [-1, 1]
	 * @param horizSpeed smoothed horizontal speed in blocks/tick (~0.0 to 0.4+)
	 * @param vertVel smoothed vertical velocity in blocks/tick (negative when falling)
	 * @param phaseRad continuous animation phase in radians
	 * @param capeLength total cape length in blocks
	 */
	public static float[] computeCapeOffset(float rowT, float colU, double horizSpeed, double vertVel,
			float phaseRad, float capeLength) {
		return computeCapeOffset(rowT, colU, horizSpeed, vertVel, phaseRad, capeLength, 1.0f);
	}

	/** Pure-Java cape vertex displacement with configurable ripple wave amplitude multiplier. */
	public static float[] computeCapeOffset(float rowT, float colU, double horizSpeed, double vertVel,
			float phaseRad, float capeLength, float waveAmpMul) {
		float t = Math.max(0f, Math.min(1f, rowT));
		// Base rest tilt (gentle drape behind back) + speed lift + falling updraft
		double speedFactor = Math.min(1.0, horizSpeed / 0.28);
		double fallLift = vertVel < 0 ? Math.min(0.55, -vertVel * 1.15) : -Math.min(0.18, vertVel * 0.45);
		double baseAngle = 0.14 + speedFactor * 0.78 + fallLift;
		baseAngle = Math.max(0.08, Math.min(1.28, baseAngle));

		// Slight curve increase near bottom hem
		float angle = (float) (baseAngle * (0.78 + 0.35 * t));
		float dist = t * capeLength;
		float back = dist * (float) Math.sin(angle);
		float down = dist * (float) Math.cos(angle);

		// Traveling wave from shoulders (pinned at t=0) to bottom hem
		float waveAmp = (0.025f + 0.075f * (float) speedFactor) * t * t * waveAmpMul;
		float ripple = (float) Math.sin(phaseRad - t * 5.2f + colU * 1.35f)
				+ 0.45f * (float) Math.cos(phaseRad * 1.6f - t * 8.5f - colU * 2.1f);
		back += ripple * waveAmp;
		return new float[]{back, down};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || p.isInvisible() || p.isFallFlying() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		float partial = camera.cameraEntityPartialTicks;
		Vec3 pos = p.getPosition(partial);
		float bodyYawDeg = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
		float yawRad = (float) Math.toRadians(bodyYawDeg);

		// Body forward is (-sin(yaw), 0, cos(yaw)); backward is (+sin(yaw), 0, -cos(yaw))
		float backX = Mth.sin(yawRad);
		float backZ = -Mth.cos(yawRad);
		// Body right is (-cos(yaw), 0, -sin(yaw))
		float rightX = -Mth.cos(yawRad);
		float rightZ = -Mth.sin(yawRad);

		boolean crouching = p.isCrouching();
		float shoulderY = p.getBbHeight() * (crouching ? 0.73f : 0.79f);
		float backAnchor = crouching ? 0.24f : 0.16f;

		PoseStack ps = new PoseStack();
		ps.translate(
				pos.x - camera.pos.x + backX * backAnchor,
				pos.y - camera.pos.y + shoulderY,
				pos.z - camera.pos.z + backZ * backAnchor);

		float len = length.floatValue();
		float halfW = width.floatValue() * 0.5f;
		float flareAmt = flare.floatValue();
		float waveAmpMul = waveAmplitude.floatValue();
		float alpha = opacity.floatValue() / 100f;
		boolean doShimmer = shimmer.isEnabled();
		boolean doTrim = edgeTrim.isEnabled();
		boolean isRainbow = rainbow.isEnabled();
		double timeSec = (System.currentTimeMillis() % 120_000L) / 1000.0;
		float rbHue = (float) ((timeSec * 0.22 * rainbowSpeed.get()) % 1.0);
		int cTop = isRainbow ? FxGeometry.rainbow(rbHue) : FxGeometry.resolveColor(useAccent.isEnabled(), topColor.argb());
		int cBot = isRainbow ? FxGeometry.rainbow(rbHue + 0.35f) : (bottomColor.argb() | 0xFF000000);
		double hSpd = smoothHorizSpeed;
		double vVel = smoothVertVel;
		float phase = (float) (timeSec * waveSpeed.get() * (2.6 + hSpd * 8.0));

		// Precompute grid vertices
		float[][] gx = new float[ROWS + 1][COLS + 1];
		float[][] gy = new float[ROWS + 1][COLS + 1];
		float[][] gz = new float[ROWS + 1][COLS + 1];
		int[][] gc = new int[ROWS + 1][COLS + 1];

		for (int r = 0; r <= ROWS; r++) {
			float rt = r / (float) ROWS;
			// Configurable flare toward the bottom hem
			float rowHalfW = halfW * (0.88f + flareAmt * rt);
			int rowBaseCol = isRainbow ? FxGeometry.rainbow(rbHue + rt * 0.42f) : WorldGeometry.lerpColor(cTop, cBot, rt);
			// Optional energy shimmer pulse running down the cape
			int rowCol = rowBaseCol;
			if (doShimmer) {
				float shimmerVal = (Mth.sin(phase * 0.85f - rt * 5.0f) + 1f) * 0.5f;
				rowCol = WorldGeometry.lerpColor(rowBaseCol, 0xFFFFFFFF, shimmerVal * 0.22f);
			}
			// Slightly brighter hem trim, softer fade near shoulder attachment
			float rowAlpha = alpha * (0.72f + 0.28f * (float) Math.sin(rt * Math.PI * 0.85f + 0.2f));
			if (doTrim && r == ROWS) {
				rowCol = WorldGeometry.lerpColor(rowBaseCol, 0xFFFFFFFF, 0.35f);
				rowAlpha = Math.min(1f, alpha * 1.05f);
			}

			for (int c = 0; c <= COLS; c++) {
				float u = (c / (float) COLS) * 2f - 1f;
				float[] off = computeCapeOffset(rt, u, hSpd, vVel, phase, len, waveAmpMul);
				float lateral = u * rowHalfW;
				gx[r][c] = backX * off[0] + rightX * lateral;
				gy[r][c] = -off[1];
				gz[r][c] = backZ * off[0] + rightZ * lateral;
				// Optional edge glow accent on outer vertical borders
				float edgeBoost = (doTrim && Math.abs(u) > 0.85f) ? 0.15f : 0f;
				int vertCol = edgeBoost > 0f ? WorldGeometry.lerpColor(rowCol, 0xFFFFFFFF, edgeBoost) : rowCol;
				gc[r][c] = WorldGeometry.withAlpha(vertCol, rowAlpha);
			}
		}

		collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buf) -> {
			for (int r = 0; r < ROWS; r++) {
				for (int c = 0; c < COLS; c++) {
					FxGeometry.quad(pose, buf,
							gx[r][c], gy[r][c], gz[r][c],
							gx[r + 1][c], gy[r + 1][c], gz[r + 1][c],
							gx[r + 1][c + 1], gy[r + 1][c + 1], gz[r + 1][c + 1],
							gx[r][c + 1], gy[r][c + 1], gz[r][c + 1],
							gc[r][c], gc[r + 1][c], gc[r + 1][c + 1], gc[r][c + 1]);
				}
			}
		});
	}
}
