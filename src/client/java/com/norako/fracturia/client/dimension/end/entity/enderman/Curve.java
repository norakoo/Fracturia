package com.norako.fracturia.client.dimension.end.entity.enderman;

/** Plusieurs valeurs qui passent en douceur par des instants choisis, sans jamais les dépasser. */
final class Curve {
	private final double[][] keys;
	private final double[][] slopes;

	private Curve(double[][] keys) {
		this.keys = keys;
		this.slopes = new double[keys.length][keys[0].length];
		for (int column = 1; column < keys[0].length; column++) {
			computeSlopes(column);
		}
	}

	/** Chaque ligne : l'instant, puis les valeurs. */
	static Curve of(double[]... keys) {
		return new Curve(keys);
	}

	static double[] key(double... values) {
		return values;
	}

	/** Une seule valeur : instant, valeur, instant, valeur... */
	static Curve line(double... pairs) {
		double[][] keys = new double[pairs.length / 2][];
		for (int i = 0; i < keys.length; i++) {
			keys[i] = new double[]{pairs[2 * i], pairs[2 * i + 1]};
		}
		return new Curve(keys);
	}

	private double gap(int i) {
		return keys[i + 1][0] - keys[i][0];
	}

	private double rise(int i, int column) {
		return (keys[i + 1][column] - keys[i][column]) / gap(i);
	}

	/** Pentes de Fritsch et Carlson. */
	private void computeSlopes(int column) {
		int last = keys.length - 1;
		if (last == 1) {
			slopes[0][column] = slopes[1][column] = rise(0, column);
			return;
		}
		for (int i = 1; i < last; i++) {
			double before = rise(i - 1, column);
			double after = rise(i, column);
			if (before * after > 0) {
				double w1 = 2 * gap(i) + gap(i - 1);
				double w2 = gap(i) + 2 * gap(i - 1);
				slopes[i][column] = (w1 + w2) / (w1 / before + w2 / after);
			}
		}
		slopes[0][column] = edge(gap(0), gap(1), rise(0, column), rise(1, column));
		slopes[last][column] = edge(gap(last - 1), gap(last - 2), rise(last - 1, column), rise(last - 2, column));
	}

	private static double edge(double gap, double nextGap, double rise, double nextRise) {
		double slope = ((2 * gap + nextGap) * rise - gap * nextRise) / (gap + nextGap);
		if (slope * rise <= 0) {
			return 0;
		}
		return rise * nextRise <= 0 && Math.abs(slope) > 3 * Math.abs(rise) ? 3 * rise : slope;
	}

	double[] at(double time) {
		double t = Math.clamp(time, keys[0][0], keys[keys.length - 1][0]);
		int i = 0;
		while (i < keys.length - 2 && t > keys[i + 1][0]) {
			i++;
		}
		double gap = gap(i);
		double u = (t - keys[i][0]) / gap;
		double toNext = u * u * (3 - 2 * u);
		double startSlope = u * (1 - u) * (1 - u) * gap;
		double endSlope = -u * u * (1 - u) * gap;
		double[] values = new double[keys[0].length - 1];
		for (int c = 1; c <= values.length; c++) {
			values[c - 1] = keys[i][c] * (1 - toNext) + keys[i + 1][c] * toNext + slopes[i][c] * startSlope + slopes[i + 1][c] * endSlope;
		}
		return values;
	}

	double value(double time) {
		return at(time)[0];
	}

	/** Passe en douceur de 0 à 1 entre deux instants. */
	static double smooth(double time, double from, double to) {
		double x = Math.clamp((time - from) / (to - from), 0, 1);
		return x * x * (3 - 2 * x);
	}

	/** Une onde qui se répète {@code count} fois par période. */
	static double wave(double time, double period, double count, double shift) {
		return Math.sin(2 * Math.PI * (count * time / period + shift));
	}

	/** Une bosse, de 0 à 1 puis à 0. */
	static double bump(double time, double middle, double width) {
		double x = (time - middle) / width;
		return Math.exp(-x * x);
	}
}
