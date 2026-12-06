package dev.angelicleader.visual;

import dev.angelicleader.visual.modules.visuals.AtmosphereMath;
import dev.angelicleader.visual.modules.visuals.ZoomMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisualMathTest {
	@Test
	void zoomApproachIsFrameRateIndependent() {
		double oneStep = ZoomMath.approach(1, 4, 0.1, 10);
		double twoSteps = ZoomMath.approach(ZoomMath.approach(1, 4, 0.05, 10), 4, 0.05, 10);
		assertEquals(oneStep, twoSteps, 1e-9);
		assertTrue(oneStep > 1 && oneStep < 4);
	}

	@Test
	void zoomApproachSnapsAndHandlesZeroSpeed() {
		assertEquals(4, ZoomMath.approach(3.9999, 4, 0.016, 10));
		assertEquals(4, ZoomMath.approach(1, 4, 0.016, 0));
		assertEquals(1, ZoomMath.approach(1, 4, 0, 10));
	}

	@Test
	void zoomScrollClamps() {
		assertEquals(4 * 1.15, ZoomMath.scroll(4, 1, 1.1, 50), 1e-9);
		assertEquals(4 / 1.15, ZoomMath.scroll(4, -1, 1.1, 50), 1e-9);
		assertEquals(50, ZoomMath.scroll(49, 1, 1.1, 50));
		assertEquals(1.1, ZoomMath.scroll(1.2, -1, 1.1, 50));
	}

	@Test
	void fixedTimeKeepsDayNumber() {
		assertEquals(6000, AtmosphereMath.fixedTime(100, 6000));
		assertEquals(3 * 24000 + 18000, AtmosphereMath.fixedTime(3 * 24000 + 500, 18000));
		assertEquals(24000 + 1000, AtmosphereMath.fixedTime(24000 + 23999, 25000));
		assertEquals(23000, AtmosphereMath.fixedTime(0, -1000));
	}

	@Test
	void cycleTimeAdvancesWithSpeed() {
		assertEquals(6000 + 200, AtmosphereMath.cycleTime(0, 6000, 20, 10));
		assertEquals(0, AtmosphereMath.cycleTime(0, 23000, 100, 10));
	}
}
