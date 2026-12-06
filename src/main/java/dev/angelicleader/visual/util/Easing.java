package dev.angelicleader.visual.util;

import java.util.function.DoubleUnaryOperator;

public enum Easing {
	LINEAR(t -> t),
	OUT_QUAD(t -> 1 - (1 - t) * (1 - t)),
	OUT_CUBIC(t -> 1 - Math.pow(1 - t, 3)),
	IN_OUT_CUBIC(t -> t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2),
	OUT_EXPO(t -> t >= 1 ? 1 : 1 - Math.pow(2, -10 * t)),
	OUT_BACK(t -> {
		double c1 = 1.70158;
		double c3 = c1 + 1;
		return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
	});

	private final DoubleUnaryOperator fn;

	Easing(DoubleUnaryOperator fn) {
		this.fn = fn;
	}

	public double apply(double t) {
		double c = Math.max(0, Math.min(1, t));
		return fn.applyAsDouble(c);
	}
}
