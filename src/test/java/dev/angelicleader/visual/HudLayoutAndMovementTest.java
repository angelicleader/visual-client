package dev.angelicleader.visual;

import dev.angelicleader.visual.gui.HudEditorScreen;
import dev.angelicleader.visual.hud.HudModule;
import dev.angelicleader.visual.modules.hud.ArmorHud;
import dev.angelicleader.visual.modules.hud.ArrayListHud;
import dev.angelicleader.visual.modules.hud.CooldownsHud;
import dev.angelicleader.visual.modules.hud.Coordinates;
import dev.angelicleader.visual.modules.hud.FpsHud;
import dev.angelicleader.visual.modules.hud.Hotkeys;
import dev.angelicleader.visual.modules.hud.KeystrokesHud;
import dev.angelicleader.visual.modules.hud.NotificationsHud;
import dev.angelicleader.visual.modules.hud.PotionHud;
import dev.angelicleader.visual.modules.hud.TargetHud;
import dev.angelicleader.visual.modules.hud.Watermark;
import dev.angelicleader.visual.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for HUD positioning, anchoring (left / centre / right), clamping on move/scale/resize,
 * HUD settings, and HUD Editor magnetic snapping logic.
 */
class HudLayoutAndMovementTest {
	private static final class BoxHud extends HudModule {
		BoxHud(String name, float x, float y, float w, float h) {
			super(name, "test hud", x, y);
			this.width = w;
			this.height = h;
		}

		void resize(float w, float h) {
			this.width = w;
			this.height = h;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, DeltaTracker delta, boolean preview) {
		}
	}

	@Test
	void leftAnchoredHudMovesClampsScalesAndSurvivesResize() {
		BoxHud hud = new BoxHud("Box", 0.25f, 0.5f, 200, 80);
		assertEquals(200f, hud.getWidth());
		assertEquals(80f, hud.getHeight());
		assertEquals(480f, hud.getX(1920), 0.5f);
		assertEquals(540f, hud.getY(1080), 0.5f);

		// Move to exact spot and read back
		hud.setPosition(350, 220, 1920, 1080);
		assertEquals(350f, hud.getX(1920), 0.5f);
		assertEquals(220f, hud.getY(1080), 0.5f);

		// Dragging outside screen clamps to [0, screen - scaledSize]
		hud.setPosition(-120, -80, 1920, 1080);
		assertEquals(0f, hud.getX(1920), 1e-4f);
		assertEquals(0f, hud.getY(1080), 1e-4f);

		hud.setPosition(5000, 3000, 1920, 1080);
		assertEquals(1920 - 200f, hud.getX(1920), 0.5f);
		assertEquals(1080 - 80f, hud.getY(1080), 0.5f);

		// Scaling updates getScaledWidth/Height and keeps element inside viewport
		hud.scale.set(1.5);
		assertEquals(300f, hud.getScaledWidth(), 1e-4f);
		assertEquals(120f, hud.getScaledHeight(), 1e-4f);
		assertTrue(hud.getX(1920) + hud.getScaledWidth() <= 1920f + 1e-3f);
		assertTrue(hud.getY(1080) + hud.getScaledHeight() <= 1080f + 1e-3f);

		// Shrinking viewport still keeps element strictly inside bounds
		for (int[] res : new int[][]{{1280, 720}, {854, 480}, {640, 360}}) {
			float x = hud.getX(res[0]);
			float y = hud.getY(res[1]);
			assertTrue(x >= 0 && x + hud.getScaledWidth() <= res[0] + 1e-3f, "X clamped at " + res[0]);
			assertTrue(y >= 0 && y + hud.getScaledHeight() <= res[1] + 1e-3f, "Y clamped at " + res[1]);
		}
	}

	@Test
	void centerAnchoredWatermarkAndNotificationsRoundTripAndStayCentered() {
		Watermark wm = new Watermark();
		NotificationsHud nh = new NotificationsHud();

		// Default positions are horizontally centred at 0.5
		assertEquals(0.5, wm.posX.get(), 1e-4);
		assertEquals(0.5, nh.posX.get(), 1e-4);
		assertEquals(960f - wm.getScaledWidth() / 2f, wm.getX(1920), 0.5f);
		assertEquals(960f - nh.getScaledWidth() / 2f, nh.getX(1920), 0.5f);

		// Default Watermark (y=17) and Notifications (y=88) do NOT share the same spot
		assertFalse(nh.sharesSpotWith(wm));

		// Moving Watermark updates posX by centre and round-trips cleanly
		wm.setPosition(400, 120, 1920, 1080);
		assertEquals(400f, wm.getX(1920), 0.5f);
		assertEquals(120f, wm.getY(1080), 0.5f);

		// Moving Notifications to Watermark's spot makes sharesSpotWith true
		nh.setPosition(wm.getX(1920) + (wm.getScaledWidth() - nh.getScaledWidth()) / 2f, 120, 1920, 1080);
		assertTrue(nh.sharesSpotWith(wm), "Co-located Notifications should report sharing spot with Watermark");

		// Clamping at edges
		wm.setPosition(-500, -100, 1920, 1080);
		assertEquals(0f, wm.getX(1920), 1e-4f);
		assertEquals(0f, wm.getY(1080), 1e-4f);
		wm.setPosition(5000, 5000, 1920, 1080);
		assertEquals(1920f - wm.getScaledWidth(), wm.getX(1920), 0.5f);
		assertEquals(1080f - wm.getScaledHeight(), wm.getY(1080), 0.5f);
	}

	@Test
	void rightAnchoredArrayListRoundTripsAndStaysRightAligned() {
		ArrayListHud al = new ArrayListHud();
		// Default right edge at 1920 - 16 = 1904
		assertEquals(1904f - al.getScaledWidth(), al.getX(1920), 1.0f);

		al.setPosition(1400, 200, 1920, 1080);
		assertEquals(1400f, al.getX(1920), 0.5f);
		assertEquals(200f, al.getY(1080), 0.5f);

		// Clamping at edges
		al.setPosition(-200, -50, 1920, 1080);
		assertEquals(0f, al.getX(1920), 1e-4f);
		assertEquals(0f, al.getY(1080), 1e-4f);
		al.setPosition(4000, 2000, 1920, 1080);
		assertEquals(1920f - al.getScaledWidth(), al.getX(1920), 0.5f);
		assertEquals(1080f - al.getScaledHeight(), al.getY(1080), 0.5f);
	}

	@Test
	void hudEditorSnapAlignsStartCentreAndEndWithinThreshold() {
		float[] targets = {0f, 960f, 1920f, 400f};

		// Start edge snaps to target 400 when within 8 px
		float[] rStart = HudEditorScreen.snap(405f, 200f, targets);
		assertEquals(400f, rStart[0], 1e-4f);
		assertEquals(400f, rStart[1], 1e-4f);

		// Centre anchor (pos + size/2) snaps to screen centre 960
		float[] rCenter = HudEditorScreen.snap(854f, 200f, targets); // centre = 954, diff = 6 <= 8
		assertEquals(860f, rCenter[0], 1e-4f);
		assertEquals(960f, rCenter[1], 1e-4f);

		// End edge (pos + size) snaps to right edge 1920
		float[] rEnd = HudEditorScreen.snap(1725f, 200f, targets); // end = 1925, diff = 5 <= 8
		assertEquals(1720f, rEnd[0], 1e-4f);
		assertEquals(1920f, rEnd[1], 1e-4f);

		// Beyond threshold (> 8 px): no snap, guide = -1
		float[] rMiss = HudEditorScreen.snap(500f, 200f, targets);
		assertEquals(500f, rMiss[0], 1e-4f);
		assertEquals(-1f, rMiss[1], 1e-4f);

		// Picks closest target when multiple targets are within threshold
		float[] multi = {395f, 402f};
		float[] rClosest = HudEditorScreen.snap(400f, 100f, multi);
		assertEquals(402f, rClosest[0], 1e-4f);
		assertEquals(402f, rClosest[1], 1e-4f);
	}

	@Test
	void hudModuleSpecificSettingsWork() {
		TargetHud th = new TargetHud();
		assertEquals(1000L, th.lingerMs());
		((dev.angelicleader.visual.setting.NumberSetting) th.getSetting("Target Lifetime")).set(1.7);
		assertEquals(1700L, th.lingerMs());

		PotionHud ph = new PotionHud();
		assertTrue(ph.hidesVanilla(), "Enabled + Hide Vanilla default true");
		((BoolSetting) ph.getSetting("Hide Vanilla")).set(false);
		assertFalse(ph.hidesVanilla());
		((BoolSetting) ph.getSetting("Hide Vanilla")).set(true);
		ph.setEnabled(false);
		assertFalse(ph.hidesVanilla(), "Disabled PotionHud must not hide vanilla effects");
	}

	@Test
	void all11HudModulesHaveValidDefaultPositionsWithin1080p() {
		List<HudModule> huds = List.of(
				new Watermark(), new TargetHud(), new PotionHud(), new Hotkeys(),
				new ArrayListHud(), new NotificationsHud(), new Coordinates(),
				new FpsHud(), new ArmorHud(), new KeystrokesHud(), new CooldownsHud());
		for (HudModule hud : huds) {
			assertTrue(hud.posX.get() >= 0 && hud.posX.get() <= 1, hud.getName() + " posX in [0,1]");
			assertTrue(hud.posY.get() >= 0 && hud.posY.get() <= 1, hud.getName() + " posY in [0,1]");
			assertEquals(1.0, hud.scale.get(), 1e-9, hud.getName() + " default scale 1.0");
			assertTrue(hud.getWidth() > 0 && hud.getHeight() > 0, hud.getName() + " positive initial size");
			float x = hud.getX(1920);
			float y = hud.getY(1080);
			assertTrue(x >= 0 && x + hud.getScaledWidth() <= 1920f, hud.getName() + " default X in 1080p");
			assertTrue(y >= 0 && y + hud.getScaledHeight() <= 1080f, hud.getName() + " default Y in 1080p");
		}
	}
}
