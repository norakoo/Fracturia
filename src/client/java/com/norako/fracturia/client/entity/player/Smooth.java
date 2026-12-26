package com.norako.fracturia.client.entity.player;

/** Une valeur qui change en douceur entre deux ticks. */
final class Smooth {
	private double before;
	double now;

	void next(double value) {
		before = now;
		now = value;
	}

	/** Va vers cette valeur sans dépasser cette vitesse. */
	void approach(double value, double step) {
		next(now + Math.clamp(value - now, -step, step));
	}

	void set(double value) {
		before = now = value;
	}

	double at(double partial) {
		return before + (now - before) * partial;
	}
}
