package dev.angelicleader.visual;

import dev.angelicleader.visual.render.FontVariants;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontVariantsTest {
	@Test
	void picksTheNearestRasterSize() {
		assertEquals(14, FontVariants.level(14f));
		assertEquals(16, FontVariants.level(16.6f));
		assertEquals(18, FontVariants.level(17.5f));
		assertEquals(9, FontVariants.level(3f));
		assertEquals(9, FontVariants.level(Float.NaN));
		assertEquals(96, FontVariants.level(400f));
	}

	@Test
	void everyLevelHasBothFontDefinitions() {
		Path dir = Path.of("src/main/resources/assets/visualclient/font");
		for (int px = 1; px <= 200; px++) {
			if (FontVariants.level(px) == px) {
				assertTrue(Files.exists(dir.resolve(FontVariants.path(px, false) + ".json")), "inter_" + px);
				assertTrue(Files.exists(dir.resolve(FontVariants.path(px, true) + ".json")), "inter_bold_" + px);
			}
		}
		assertTrue(Files.exists(dir.resolve("inter_ofl_license.txt")));
	}
}
