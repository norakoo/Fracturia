package com.norako.fracturia.client.dimension.end.entity.enderman;

import java.util.function.DoubleFunction;
import org.jspecify.annotations.Nullable;

/**
 * Un mouvement continu. Chaque articulation suit sa consigne comme un ressort : le buste part, la tête et les mains suivent
 * en retard et dépassent un peu. Tout est calculé une seule fois.
 */
final class EndermanGesture {
	private static final int STEPS_PER_SECOND = 400;
	private static final int SPRUNG = Stance.LEFT_FOOT;
	/** Vivacité, amortissement et réponse de chaque articulation, dans l'ordre des consignes. */
	private static final double[][] SPRINGS = {
		{4.5, 1, 0.6}, {4.5, 1, 0.6}, {4.5, 1, 0.6}, {3.6, 0.8, 0.7}, {3.6, 0.8, 0.7}, {3.6, 0.8, 0.7},
		{3, 0.72, 0.6}, {3, 0.72, 0.6}, {3, 0.72, 0.6}, {4, 0.65, 0.8},
		{2.6, 0.62, 0.6}, {2.6, 0.62, 0.6}, {2, 0.55, 0.35}, {2, 0.6, 0.5},
		{2.6, 0.62, 0.6}, {2.6, 0.62, 0.6}, {2, 0.55, 0.35}, {2, 0.6, 0.5}
	};

	/** Retouche la pose une fois l'inertie calculée. */
	interface Finish {
		void apply(EndermanPose pose, double time, Stance stance);
	}

	final double duration;
	private final boolean loop;
	private final @Nullable Finish finish;
	private final float[][] table;

	/** @param stiffness plus haut : plus sec */
	EndermanGesture(double duration, boolean loop, double stiffness, DoubleFunction<Stance> order, @Nullable Finish finish) {
		this.duration = duration;
		this.loop = loop;
		this.finish = finish;
		this.table = bake(order, stiffness);
	}

	EndermanGesture(double duration, boolean loop, double stiffness, DoubleFunction<Stance> order) {
		this(duration, loop, stiffness, order, null);
	}

	private float[][] bake(DoubleFunction<Stance> order, double stiffness) {
		int steps = (int) Math.round(duration * STEPS_PER_SECOND);
		double dt = duration / steps;
		double[][] orders = new double[steps + 1][];
		for (int i = 0; i <= steps; i++) {
			orders[i] = order.apply(i * dt).values;
		}
		float[][] result = new float[steps + 1][Stance.SIZE];
		double[] at = orders[0].clone();
		double[] speed = new double[SPRUNG];
		double[] previous = orders[0].clone();
		// Une boucle tourne plusieurs fois à vide : sa fin rejoint alors exactement son début.
		for (int round = 0; round < (loop ? 4 : 1); round++) {
			for (int i = 0; i <= steps; i++) {
				if (loop && i == steps) {
					break;
				}
				for (int c = 0; c < Stance.SIZE; c++) {
					result[i][c] = (float) (c < SPRUNG ? at[c] : orders[i][c]);
				}
				for (int c = 0; c < SPRUNG; c++) {
					double frequency = SPRINGS[c][0] * stiffness;
					double k1 = SPRINGS[c][1] / (Math.PI * frequency);
					double k2 = 1 / Math.pow(2 * Math.PI * frequency, 2);
					double k3 = SPRINGS[c][2] * SPRINGS[c][1] / (2 * Math.PI * frequency);
					double change = (orders[i][c] - previous[c]) / dt;
					previous[c] = orders[i][c];
					at[c] += dt * speed[c];
					speed[c] += dt * (orders[i][c] + k3 * change - at[c] - k1 * speed[c]) / k2;
				}
			}
		}
		if (loop) {
			result[steps] = result[0].clone();
		}
		return result;
	}

	EndermanPose at(double time) {
		double t = loop ? time - Math.floor(time / duration) * duration : Math.clamp(time, 0, duration);
		double index = t / duration * (table.length - 1);
		int i = Math.min(table.length - 2, (int) index);
		double part = index - i;
		double[] values = new double[Stance.SIZE];
		for (int c = 0; c < values.length; c++) {
			values[c] = table[i][c] * (1 - part) + table[i + 1][c] * part;
		}
		Stance stance = new Stance(values);
		EndermanPose pose = stance.pose();
		if (finish != null) {
			finish.apply(pose, t, stance);
		}
		pose.keepHandsAboveGround();
		return pose;
	}
}
