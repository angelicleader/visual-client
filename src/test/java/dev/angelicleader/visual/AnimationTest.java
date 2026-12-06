package dev.angelicleader.visual;

import dev.angelicleader.visual.notification.Notification;
import dev.angelicleader.visual.notification.NotificationManager;
import dev.angelicleader.visual.util.Animation;
import dev.angelicleader.visual.util.ColorUtil;
import dev.angelicleader.visual.util.Easing;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class AnimationTest {
	@Test
	void easingEndpointsAndClamp() {
		for (Easing e : Easing.values()) {
			assertEquals(0, e.apply(0), 1e-9, e.name());
			assertEquals(1, e.apply(1), 1e-9, e.name());
			assertEquals(e.apply(1), e.apply(5), 1e-9, "clamped above 1: " + e);
		}
		assertTrue(Easing.OUT_CUBIC.apply(0.5) > 0.5, "out curves are ahead of linear");
	}

	@Test
	void animationIsTimeBasedNotFrameBased() {
		AtomicLong clock = new AtomicLong(1000);
		Animation a = new Animation(0, 200, Easing.LINEAR, clock::get);
		a.animateTo(1);
		assertEquals(0, a.get(), 1e-9);
		clock.addAndGet(100);
		// same answer no matter how often it is sampled (30/60/144 FPS behave the same)
		for (int i = 0; i < 10; i++) {
			assertEquals(0.5, a.get(), 1e-9);
		}
		clock.addAndGet(150);
		assertEquals(1, a.get(), 1e-9);
		assertTrue(a.isDone());
	}

	@Test
	void retargetContinuesFromCurrentValue() {
		AtomicLong clock = new AtomicLong(0);
		Animation a = new Animation(0, 100, Easing.LINEAR, clock::get);
		a.animateTo(1);
		clock.set(50);
		a.animateTo(0);
		assertEquals(0.5, a.get(), 1e-9, "no jump when reversing mid-way");
		clock.set(100);
		assertEquals(0.25, a.get(), 1e-9);
		a.snapTo(0.7);
		assertEquals(0.7, a.get(), 1e-9);
	}

	@Test
	void notificationsExpireAfterExitAnimation() {
		AtomicLong clock = new AtomicLong(0);
		NotificationManager nm = new NotificationManager(clock::get);
		nm.push("A", "a", Notification.Type.INFO, 1000);
		clock.set(1000);
		nm.tick();
		assertEquals(1, nm.getActive().size(), "kept during exit animation");
		assertTrue(nm.getActive().getFirst().isExpired(clock.get()));
		clock.set(1000 + NotificationManager.EXIT_MS);
		nm.tick();
		assertTrue(nm.getActive().isEmpty());
	}

	@Test
	void notificationsCapped() {
		NotificationManager nm = new NotificationManager(() -> 0);
		for (int i = 0; i < NotificationManager.MAX + 4; i++) {
			nm.push("N" + i, "", Notification.Type.INFO, 1000);
		}
		assertEquals(NotificationManager.MAX, nm.getActive().size());
		assertEquals("N" + (NotificationManager.MAX + 3), nm.getActive().getLast().title());
	}

	@Test
	void colorHelpers() {
		assertEquals(0x806C5CE7, ColorUtil.withAlpha(0xFF6C5CE7, 0x80));
		assertEquals(0x80FFFFFF, ColorUtil.multiplyAlpha(0xFFFFFFFF, 0.5f));
		assertEquals(0xFF808080, ColorUtil.lerp(0xFF000000, 0xFFFFFFFF, 0.502f));
		assertEquals(0xFFFF4D5E, ColorUtil.healthColor(0));
		assertEquals(0xFF4DE08A, ColorUtil.healthColor(1));
		assertEquals(0, ColorUtil.multiplyAlpha(0xFF000000, -3) >>> 24);
	}
}
