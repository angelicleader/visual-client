package dev.angelicleader.visual.render;

/**
 * Picks the pre-rasterised size of the client font closest to the size text is drawn at on screen. Each variant is
 * the same Inter TTF definition (9 GUI units per em) rasterised at a different oversample, so glyphs are drawn at
 * about 1:1 physical pixels and sampled with linear filtering: smooth, not pixelated, at any GUI scale.
 * Pure Java (unit-tested); the levels must match the font/inter_&lt;px&gt;.json files.
 */
public final class FontVariants {
	/** Physical pixels per em of the shipped variants (font/inter_N.json, font/inter_bold_N.json). */
	static final int[] LEVELS = {9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 27, 30, 34, 38, 43, 48, 54, 60, 72, 84, 96};

	private FontVariants() {
	}

	/** The variant level (pixels per em) nearest, in ratio, to the target pixel size. */
	public static int level(float targetPixelsPerEm) {
		if (!(targetPixelsPerEm > LEVELS[0])) {
			return LEVELS[0];
		}
		int best = LEVELS[0];
		double bestErr = Double.MAX_VALUE;
		for (int l : LEVELS) {
			double err = Math.abs(Math.log(l / (double) targetPixelsPerEm));
			if (err < bestErr) {
				bestErr = err;
				best = l;
			}
		}
		return best;
	}

	/** Font id path of a variant: inter_14 / inter_bold_14. */
	public static String path(int level, boolean bold) {
		return (bold ? "inter_bold_" : "inter_") + level;
	}
}
