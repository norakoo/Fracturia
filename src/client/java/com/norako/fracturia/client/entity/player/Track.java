package com.norako.fracturia.client.entity.player;

import java.util.ArrayList;
import java.util.List;

/** Plusieurs valeurs qui coulent d'une pose clé à la suivante, et reviennent au début à la fin du tour. */
final class Track {
	private final double period;
	private final int size;
	private final double[] rest;
	private final List<double[]> keys = new ArrayList<>();
	private double[][] slopes = {};

	/** @param rest les valeurs gardées tant qu'aucune pose clé n'est donnée */
	Track(double period, double... rest) {
		this.period = period;
		this.size = rest.length;
		this.rest = rest;
	}

	/** Les valeurs qui manquent valent 0. */
	void add(double time, double... values) {
		double[] key = new double[size + 1];
		key[0] = time;
		System.arraycopy(values, 0, key, 1, values.length);
		keys.add(key);
	}

	/** Une valeur parmi toutes celles des tours d'avant et d'après. */
	private double key(int i, int column) {
		int count = keys.size();
		double value = keys.get(Math.floorMod(i, count))[column];
		return column == 0 ? value + period * Math.floorDiv(i, count) : value;
	}

	private double rise(int i, int column) {
		return (key(i + 1, column) - key(i, column)) / (key(i + 1, 0) - key(i, 0));
	}

	private static double bend(double from, double to) {
		return Math.abs(to - from) + Math.abs(to + from) / 2;
	}

	/** Pentes d'Akima : une pose qui change brusquement ne fait pas trembler ses voisines. */
	private double slope(int i, int column) {
		double before = rise(i - 1, column);
		double after = rise(i, column);
		double calmAfter = bend(after, rise(i + 1, column));
		double calmBefore = bend(rise(i - 2, column), before);
		double sum = calmAfter + calmBefore;
		return sum < 1e-9 ? 0 : (calmAfter * before + calmBefore * after) / sum;
	}

	private void computeSlopes() {
		slopes = new double[keys.size()][size + 1];
		for (int i = 0; i < slopes.length; i++) {
			for (int column = 1; column <= size; column++) {
				slopes[i][column] = slope(i, column);
			}
		}
	}

	double[] at(double time) {
		double[] values = new double[size];
		if (keys.isEmpty()) {
			return rest.clone();
		}
		if (keys.size() == 1) {
			System.arraycopy(keys.getFirst(), 1, values, 0, size);
			return values;
		}
		if (slopes.length != keys.size()) {
			computeSlopes();
		}
		double t = time - period * Math.floor(time / period);
		int i = -1;
		while (t >= key(i + 1, 0)) {
			i++;
		}
		double gap = key(i + 1, 0) - key(i, 0);
		double u = (t - key(i, 0)) / gap;
		double toNext = u * u * (3 - 2 * u);
		double startSlope = u * (1 - u) * (1 - u) * gap;
		double endSlope = -u * u * (1 - u) * gap;
		double[] start = slopes[Math.floorMod(i, slopes.length)];
		double[] end = slopes[Math.floorMod(i + 1, slopes.length)];
		for (int c = 1; c <= size; c++) {
			values[c - 1] = key(i, c) * (1 - toNext) + key(i + 1, c) * toNext + start[c] * startSlope + end[c] * endSlope;
		}
		return values;
	}
}
