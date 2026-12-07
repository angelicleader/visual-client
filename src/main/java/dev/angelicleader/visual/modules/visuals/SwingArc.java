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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Iconic YouGame/Pulse 3D glowing crescent slash arc spawned in world space whenever your main hand swings,
 * sweeping smoothly across your view direction and fading cleanly.
 */
public class SwingArc extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 1.55, 0.8, 3.0, 0.05));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 0.34, 0.1, 0.8, 0.02));
	public final NumberSetting sweepAngle = add(new NumberSetting("Sweep Angle", 125, 60, 180, 5, "°"));
	public final NumberSetting rollAngle = add(new NumberSetting("Slash Tilt", 18, 0, 60, 2, "°"));
	public final NumberSetting duration = add(new NumberSetting("Duration", 260, 120, 600, 20, "ms"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 80, 10, 100, 5, "%"));
	public final BoolSetting alternateCombo = add(new BoolSetting("Alternate Combo", true));
	public final BoolSetting doubleSlash = add(new BoolSetting("Inner Edge Glow", true));
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
	public final NumberSetting rainbowSpeed = add(new NumberSetting("Rainbow Speed", 1.0, 0.2, 4.0, 0.1).visibleWhen(() -> rainbow.isEnabled()));
	public final BoolSetting useAccent = add(new BoolSetting("Accent Color", true).visibleWhen(() -> !rainbow.isEnabled()));
	public final ColorSetting firstColor = add(new ColorSetting("First Color", 0xFFB48CFF).visibleWhen(() -> !rainbow.isEnabled() && !useAccent.isEnabled()));
	public final ColorSetting secondColor = add(new ColorSetting("Second Color", 0xFF5AC8FA).visibleWhen(() -> !rainbow.isEnabled()));
	public final BoolSetting firstPerson = add(new BoolSetting("First Person", true));

	private static final int SEGMENTS = 28;
	private static final long DEDUP_MS = 75L;

	private record Slash(double ox, double oy, double oz, float yawDeg, float pitchDeg, float rollDeg,
			float sweepDir, float radius, float thickness, float sweepRad, long startMs, long durationMs) {
	}

	private final List<Slash> slashes = new ArrayList<>();
	private boolean wasSwinging;
	private float lastSwingAnim;
	private long lastSpawnMs;
	private int slashCounter;

	public SwingArc() {
		super("Swing Arc", "Glowing 3D crescent slash arc when swinging", Category.VISUALS);
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			slashes.clear();
			wasSwinging = false;
			lastSwingAnim = 0f;
			return;
		}
		boolean swinging = p.isSwinging();
		float anim = p.getSwingAnimation(1f);
		LivingEntity.SwingDescription desc = p.getCurrentSwing();
		boolean mainHand = desc == null || desc.hand() == InteractionHand.MAIN_HAND;
		if (swinging && mainHand && (!wasSwinging || anim < lastSwingAnim - 0.15f)) {
			spawnSlash(p);
		}
		wasSwinging = swinging;
		lastSwingAnim = anim;

		long now = System.currentTimeMillis();
		pruneExpired(now);
	}

	/** Triggered from AttackEntityCallback so entity hits always emit a crisp arc. */
	public void onAttack(LocalPlayer player) {
		if (!isEnabled() || player == null) {
			return;
		}
		spawnSlash(player);
	}

	private void spawnSlash(LocalPlayer player) {
		long now = System.currentTimeMillis();
		if (now - lastSpawnMs < DEDUP_MS) {
			return;
		}
		lastSpawnMs = now;
		Vec3 eye = player.getEyePosition();
		// Anchor slightly below eye level so first-person crescent frames cleanly in front of the player
		double oy = eye.y - 0.22;
		float handDir = player.getMainArm() == HumanoidArm.RIGHT ? 1f : -1f;
		float baseRoll = rollAngle.floatValue();
		boolean alt = alternateCombo.isEnabled();
		// Alternate subtle diagonal tilt for stylish multi-hit combos when enabled
		int idx = slashCounter++;
		float rollDeg = (alt ? ((idx & 1) == 0 ? baseRoll : -baseRoll * 0.9f) : baseRoll) * handDir;
		float sweepDir = (alt && (idx & 1) == 1) ? -handDir : handDir;
		float sweepRad = (float) Math.toRadians(sweepAngle.get());
		slashes.add(new Slash(eye.x, oy, eye.z, player.getYRot(), player.getXRot(), rollDeg,
				sweepDir, radius.floatValue(), thickness.floatValue(), sweepRad, now, duration.intValue()));
		if (slashes.size() > 8) {
			slashes.removeFirst();
		}
	}

	private void pruneExpired(long now) {
		Iterator<Slash> it = slashes.iterator();
		while (it.hasNext()) {
			Slash s = it.next();
			if (now - s.startMs() >= s.durationMs()) {
				it.remove();
			}
		}
	}

	@Override
	protected void onDisable() {
		slashes.clear();
		wasSwinging = false;
		lastSwingAnim = 0f;
	}

	/** Pure-Java crescent width taper in [0, 1] along normalized arc position {@code u} in [0, 1]. */
	public static float crescentProfile(float u) {
		float clamped = Math.max(0f, Math.min(1f, u));
		float s = (float) Math.sin(clamped * Math.PI);
		// Slight leading-edge bias so the cutting head feels sharp and sweeping
		return (float) Math.pow(s, 0.75) * (0.65f + 0.35f * clamped);
	}

	/** Pure-Java sweep head/tail normalized range [tail, head] for animation progress {@code progress} in [0, 1]. */
	public static float[] sweepWindow(float progress) {
		float p = Math.max(0f, Math.min(1f, progress));
		float head = 1f - (float) Math.pow(1f - p, 3.0);
		float tail = Math.max(0f, p * p * 0.85f - 0.08f);
		if (tail > head) {
			tail = head;
		}
		return new float[]{tail, head};
	}

	public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
		if (slashes.isEmpty() || (camera.isFirstPerson && !firstPerson.isEnabled())) {
			return;
		}
		long now = System.currentTimeMillis();
		pruneExpired(now);
		if (slashes.isEmpty()) {
			return;
		}

		Vec3 cam = camera.pos;
		float baseAlpha = opacity.floatValue() / 100f;
		boolean innerGlow = doubleSlash.isEnabled();
		int c1;
		int c2;
		if (rainbow.isEnabled()) {
			float hue = (float) (((now / 1000.0) * 0.25 * rainbowSpeed.get()) % 1.0);
			c1 = FxGeometry.rainbow(hue);
			c2 = FxGeometry.rainbow(hue + 0.30f);
		} else {
			c1 = FxGeometry.resolveColor(useAccent.isEnabled(), firstColor.argb());
			c2 = secondColor.argb() | 0xFF000000;
		}
		List<Slash> snapshot = List.copyOf(slashes);

		collector.submitCustomGeometry(new PoseStack(), RenderTypes.debugQuads(), (pose, buf) -> {
			for (Slash s : snapshot) {
				float p = Math.max(0f, Math.min(1f, (now - s.startMs()) / (float) s.durationMs()));
				float[] win = sweepWindow(p);
				float tailT = win[0];
				float headT = win[1];
				if (headT - tailT < 0.01f) {
					continue;
				}
				float fade = p < 0.15f ? p / 0.15f : 1f - (p - 0.15f) / 0.85f;
				float slashAlpha = baseAlpha * Math.max(0f, fade);
				if (slashAlpha <= 0.01f) {
					continue;
				}

				// Construct orthonormal basis (forward, right, up) from yaw/pitch/roll
				float yawRad = (float) Math.toRadians(s.yawDeg());
				float pitchRad = (float) Math.toRadians(s.pitchDeg());
				float cosP = Mth.cos(pitchRad), sinP = Mth.sin(pitchRad);
				float cosY = Mth.cos(yawRad), sinY = Mth.sin(yawRad);

				float fx = -sinY * cosP;
				float fy = -sinP;
				float fz = cosY * cosP;

				// Horizontal right perpendicular to forward
				float rx = -cosY;
				float ry = 0f;
				float rz = -sinY;

				// Up = right x forward
				float ux = ry * fz - rz * fy;
				float uy = rz * fx - rx * fz;
				float uz = rx * fy - ry * fx;

				// Apply roll rotation to right & up around forward
				float rollRad = (float) Math.toRadians(s.rollDeg());
				float cosR = Mth.cos(rollRad), sinR = Mth.sin(rollRad);
				float rrx = rx * cosR + ux * sinR;
				float rry = ry * cosR + uy * sinR;
				float rrz = rz * cosR + uz * sinR;

				float ox = (float) (s.ox() - cam.x);
				float oy = (float) (s.oy() - cam.y);
				float oz = (float) (s.oz() - cam.z);

				float outerR = s.radius() * (0.94f + 0.12f * p);
				float halfSweep = s.sweepRad() * 0.5f;

				for (int i = 0; i < SEGMENTS; i++) {
					float u0 = i / (float) SEGMENTS;
					float u1 = (i + 1) / (float) SEGMENTS;
					float t0 = tailT + (headT - tailT) * u0;
					float t1 = tailT + (headT - tailT) * u1;

					float ang0 = (-halfSweep + t0 * s.sweepRad()) * s.sweepDir();
					float ang1 = (-halfSweep + t1 * s.sweepRad()) * s.sweepDir();

					float ca0 = Mth.cos(ang0), sa0 = Mth.sin(ang0);
					float ca1 = Mth.cos(ang1), sa1 = Mth.sin(ang1);

					float d0x = fx * ca0 + rrx * sa0;
					float d0y = fy * ca0 + rry * sa0;
					float d0z = fz * ca0 + rrz * sa0;

					float d1x = fx * ca1 + rrx * sa1;
					float d1y = fy * ca1 + rry * sa1;
					float d1z = fz * ca1 + rrz * sa1;

					float w0 = s.thickness() * crescentProfile(u0);
					float w1 = s.thickness() * crescentProfile(u1);
					float inR0 = Math.max(0.15f, outerR - w0);
					float inR1 = Math.max(0.15f, outerR - w1);

					int colOuter0 = WorldGeometry.lerpColor(c2, c1, u0);
					int colOuter1 = WorldGeometry.lerpColor(c2, c1, u1);
					int colCore0 = WorldGeometry.lerpColor(colOuter0, 0xFFFFFFFF, 0.45f);
					int colCore1 = WorldGeometry.lerpColor(colOuter1, 0xFFFFFFFF, 0.45f);

					float edgeFade0 = (float) Math.sin(u0 * Math.PI);
					float edgeFade1 = (float) Math.sin(u1 * Math.PI);

					int outC0 = WorldGeometry.withAlpha(colCore0, slashAlpha * edgeFade0);
					int outC1 = WorldGeometry.withAlpha(colCore1, slashAlpha * edgeFade1);
					int inC0 = WorldGeometry.withAlpha(colOuter0, slashAlpha * 0.12f * edgeFade0);
					int inC1 = WorldGeometry.withAlpha(colOuter1, slashAlpha * 0.12f * edgeFade1);

					FxGeometry.quad(pose, buf,
							ox + d0x * inR0, oy + d0y * inR0, oz + d0z * inR0,
							ox + d0x * outerR, oy + d0y * outerR, oz + d0z * outerR,
							ox + d1x * outerR, oy + d1y * outerR, oz + d1z * outerR,
							ox + d1x * inR1, oy + d1y * inR1, oz + d1z * inR1,
							inC0, outC0, outC1, inC1);

					if (innerGlow) {
						float hiIn0 = Math.max(0.15f, outerR - w0 * 0.28f);
						float hiIn1 = Math.max(0.15f, outerR - w1 * 0.28f);
						int white0 = WorldGeometry.withAlpha(0xFFFFFFFF, slashAlpha * 0.8f * edgeFade0);
						int white1 = WorldGeometry.withAlpha(0xFFFFFFFF, slashAlpha * 0.8f * edgeFade1);
						int fade0 = WorldGeometry.withAlpha(colCore0, 0f);
						int fade1 = WorldGeometry.withAlpha(colCore1, 0f);
						FxGeometry.quad(pose, buf,
								ox + d0x * hiIn0, oy + d0y * hiIn0, oz + d0z * hiIn0,
								ox + d0x * outerR, oy + d0y * outerR, oz + d0z * outerR,
								ox + d1x * outerR, oy + d1y * outerR, oz + d1z * outerR,
								ox + d1x * hiIn1, oy + d1y * hiIn1, oz + d1z * hiIn1,
								fade0, white0, white1, fade1);
					}
				}
			}
		});
	}
}
