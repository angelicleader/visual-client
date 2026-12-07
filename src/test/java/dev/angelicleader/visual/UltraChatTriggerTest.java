package dev.angelicleader.visual;

import dev.angelicleader.visual.gui.UltraChatTrigger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class UltraChatTriggerTest {
	@BeforeEach
	@AfterEach
	void clearPendingOpenFlag() {
		UltraChatTrigger.consumePendingOpen();
	}

	@Test
	void matchesExactCaseInsensitiveAndTrimmed() {
		assertEquals("Ultra213", UltraChatTrigger.TRIGGER);
		assertTrue(UltraChatTrigger.matches("Ultra213"));
		assertTrue(UltraChatTrigger.matches("ultra213"));
		assertTrue(UltraChatTrigger.matches("ULTRA213"));
		assertTrue(UltraChatTrigger.matches("uLtRa213"));
		assertTrue(UltraChatTrigger.matches("  Ultra213  "));
		assertTrue(UltraChatTrigger.matches("\t ultra213 \n"));
	}

	@Test
	void rejectsNullEmptySubstringsCommandsAndNearMisses() {
		assertFalse(UltraChatTrigger.matches(null));
		assertFalse(UltraChatTrigger.matches(""));
		assertFalse(UltraChatTrigger.matches("   "));
		assertFalse(UltraChatTrigger.matches("Ultra213!"));
		assertFalse(UltraChatTrigger.matches("hi Ultra213"));
		assertFalse(UltraChatTrigger.matches("hello Ultra213"));
		assertFalse(UltraChatTrigger.matches("Ultra213 hello"));
		assertFalse(UltraChatTrigger.matches("/Ultra213"));
		assertFalse(UltraChatTrigger.matches("/say Ultra213"));
		assertFalse(UltraChatTrigger.matches("Ultra214"));
		assertFalse(UltraChatTrigger.matches("Ultra 213"));
		assertFalse(UltraChatTrigger.matches("Ultra21"));
	}

	@Test
	void pendingOpenIsOneShotAndReusable() {
		assertFalse(UltraChatTrigger.consumePendingOpen());

		UltraChatTrigger.requestOpen();
		assertTrue(UltraChatTrigger.consumePendingOpen());
		assertFalse(UltraChatTrigger.consumePendingOpen(), "second consume must return false");

		// Duplicate requests coalesce to a single open
		UltraChatTrigger.requestOpen();
		UltraChatTrigger.requestOpen();
		assertTrue(UltraChatTrigger.consumePendingOpen());
		assertFalse(UltraChatTrigger.consumePendingOpen());
	}

	@Test
	void pendingOpenConsumeIsThreadSafeOneShot() throws Exception {
		int threads = 8;
		UltraChatTrigger.requestOpen();
		CountDownLatch ready = new CountDownLatch(threads);
		CountDownLatch go = new CountDownLatch(1);
		AtomicInteger winners = new AtomicInteger();

		try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				futures.add(pool.submit(() -> {
					ready.countDown();
					try {
						go.await(5, TimeUnit.SECONDS);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
						return;
					}
					if (UltraChatTrigger.consumePendingOpen()) {
						winners.incrementAndGet();
					}
				}));
			}
			assertTrue(ready.await(5, TimeUnit.SECONDS));
			go.countDown();
			for (Future<?> f : futures) {
				f.get(5, TimeUnit.SECONDS);
			}
		}
		assertEquals(1, winners.get(), "exactly one thread should consume the pending open flag");
		assertFalse(UltraChatTrigger.consumePendingOpen());
	}

	@Test
	void handleOutgoingChatCancelsTriggerAndSchedulesOnClientExecutor() {
		List<Runnable> queued = new ArrayList<>();
		AtomicInteger runs = new AtomicInteger();
		Runnable onToggle = () -> {
			runs.incrementAndGet();
			UltraChatTrigger.requestOpen();
		};

		// Non-matching chat messages pass through untouched
		assertTrue(UltraChatTrigger.handleOutgoingChat("hello world", onToggle, queued::add));
		assertTrue(UltraChatTrigger.handleOutgoingChat("/say Ultra213", onToggle, queued::add));
		assertTrue(UltraChatTrigger.handleOutgoingChat(null, onToggle, queued::add));
		assertTrue(queued.isEmpty());
		assertEquals(0, runs.get());
		assertFalse(UltraChatTrigger.consumePendingOpen());

		// Trigger cancels chat send (returns false) and queues onToggle onto client executor
		assertFalse(UltraChatTrigger.handleOutgoingChat("  ultra213  ", onToggle, queued::add));
		assertEquals(1, queued.size());
		assertEquals(0, runs.get(), "must defer via executor rather than running prematurely");

		queued.removeFirst().run();
		assertEquals(1, runs.get());
		assertTrue(UltraChatTrigger.consumePendingOpen());
		assertFalse(UltraChatTrigger.consumePendingOpen());
	}

	@Test
	void handleOutgoingChatFallsBackWhenExecutorNullAndRejectsNullCallback() {
		AtomicInteger runs = new AtomicInteger();
		assertFalse(UltraChatTrigger.handleOutgoingChat("Ultra213", runs::incrementAndGet, null));
		assertEquals(1, runs.get());

		assertThrows(NullPointerException.class, () -> UltraChatTrigger.register(null));
		assertThrows(NullPointerException.class,
				() -> UltraChatTrigger.handleOutgoingChat("Ultra213", null, Runnable::run));
	}
}
