package dev.angelicleader.visual;

import com.google.gson.JsonPrimitive;
import dev.angelicleader.visual.setting.BindSetting;
import dev.angelicleader.visual.setting.BoolSetting;
import dev.angelicleader.visual.setting.ColorSetting;
import dev.angelicleader.visual.setting.ModeSetting;
import dev.angelicleader.visual.setting.NumberSetting;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {
	@Test
	void numberClampsAndSnaps() {
		NumberSetting n = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
		n.set(3.0);
		assertEquals(2.0, n.get());
		n.set(-1.0);
		assertEquals(0.5, n.get());
		n.set(1.234);
		assertEquals(1.25, n.get(), 1e-9);
		n.set(Double.NaN);
		assertEquals(0.5, n.get());
	}

	@Test
	void numberProgressAndFormat() {
		NumberSetting n = new NumberSetting("Opacity", 50, 0, 100, 1, "%");
		assertEquals(0.5, n.getProgress(), 1e-9);
		n.setProgress(0.256);
		assertEquals(26, n.intValue());
		assertEquals("26%", n.format());
		NumberSetting f = new NumberSetting("Linger", 1.5, 0, 5, 0.1, "s");
		assertEquals("1.5s", f.format());
	}

	@Test
	void numberRejectsBadBounds() {
		assertThrows(IllegalArgumentException.class, () -> new NumberSetting("x", 0, 2, 1, 1));
	}

	@Test
	void modeCyclesAndIgnoresUnknown() {
		ModeSetting m = new ModeSetting("Mode", "A", "A", "B", "C");
		m.cycle(true);
		assertEquals("B", m.get());
		m.cycle(false);
		m.cycle(false);
		assertEquals("C", m.get());
		m.set("nope");
		assertEquals("C", m.get());
		m.set("a");
		assertEquals("A", m.get(), "case-insensitive match keeps canonical spelling");
		assertThrows(IllegalArgumentException.class, () -> new ModeSetting("Bad", "X", "A"));
	}

	@Test
	void colorHexRoundTrip() {
		assertEquals(0xFF6C5CE7, ColorSetting.parseHex("#6C5CE7"));
		assertEquals(0x806C5CE7, ColorSetting.parseHex("806C5CE7"));
		assertEquals(0xFFFFFFFF, ColorSetting.parseHex("#fff"));
		assertNull(ColorSetting.parseHex("#12"));
		assertNull(ColorSetting.parseHex("zzzzzz"));
		ColorSetting c = new ColorSetting("Accent", 0xFF000000);
		assertTrue(c.fromJson(new JsonPrimitive("#FF6C5CE7")));
		assertEquals("#FF6C5CE7", c.toJson().getAsString());
		assertFalse(c.fromJson(new JsonPrimitive("garbage")));
		assertEquals(0xFF6C5CE7, c.argb());
	}

	@Test
	void bindNoneAndMatch() {
		BindSetting b = new BindSetting("Bind", BindSetting.NONE);
		assertFalse(b.isBound());
		assertFalse(b.matches(-1));
		b.set(229);
		assertTrue(b.matches(229));
		b.set(-50);
		assertEquals(BindSetting.NONE, b.key());
	}

	@Test
	void listenerFiresOnlyOnChange() {
		AtomicInteger calls = new AtomicInteger();
		BoolSetting b = new BoolSetting("Flag", false).onChange(v -> calls.incrementAndGet());
		b.set(false);
		assertEquals(0, calls.get());
		b.toggle();
		b.toggle();
		assertEquals(2, calls.get());
	}

	@Test
	void boolRejectsWrongJsonType() {
		BoolSetting b = new BoolSetting("Flag", true);
		assertFalse(b.fromJson(new JsonPrimitive("yes")));
		assertTrue(b.isEnabled());
	}
}
