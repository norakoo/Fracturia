package com.norako.fracturia.client.dimension.end.entity.enderman;

import java.util.function.DoubleFunction;

/**
 * Un mouvement en saccades : l'Enderman tient une pose, puis saute à la suivante comme s'il se téléportait.
 *
 * @param duration en secondes
 * @param speed    vitesse au sol, en pixels par seconde : le corps reste planté entre deux sauts, puis rattrape le chemin
 * @param limbs    de combien la tête part avant le corps, et les bras après (0 : tout ensemble)
 */
record JerkyMotion(DoubleFunction<EndermanPose> gesture, double duration, boolean loop, double speed, double limbs, Beat[] beats, Blink[] blinks) {
	/**
	 * @param start quand il saute
	 * @param shown l'instant du mouvement qu'il montre alors
	 * @param rate  à quelle vitesse la pose continue d'avancer : 1, normalement ; 0,2, presque figé
	 * @param side  décalage sur le côté, en pixels
	 */
	record Beat(double start, double shown, double rate, double side) {
	}

	/** Il est ailleurs, le temps de quelques images. */
	record Blink(double start, double length, double x, double z) {
	}

	private static final double HEAD_LEAD = -0.045;
	private static final double ARM_LAG = 0.035;
	private static final double FOREARM_LAG = 0.055;

	static Beat beat(double start, double shown) {
		return new Beat(start, shown, 0.18, 0);
	}

	static Beat beat(double start, double shown, double rate) {
		return new Beat(start, shown, rate, 0);
	}

	static Beat beat(double start, double shown, double rate, double side) {
		return new Beat(start, shown, rate, side);
	}

	static Beat[] beats(Beat... beats) {
		return beats;
	}

	static Blink blink(double start, double length, double x, double z) {
		return new Blink(start, length, x, z);
	}

	private double cycle(double time) {
		return loop ? Math.floor(time / duration) : 0;
	}

	/** Le battement en cours ; -1 : le dernier du tour précédent. */
	private int beatAt(double inCycle) {
		int index = -1;
		for (int i = 0; i < beats.length && beats[i].start <= inCycle + 1.0E-9; i++) {
			index = i;
		}
		return index;
	}

	private int blinkAt(double inCycle) {
		for (int i = 0; i < blinks.length; i++) {
			if (blinks[i].start <= inCycle && inCycle < blinks[i].start + blinks[i].length) {
				return i;
			}
		}
		return -1;
	}

	/** Change à chaque saut. */
	long jump(double time) {
		double cycle = cycle(time);
		double t = time - cycle * duration;
		int beat = beatAt(t);
		long turn = (long) cycle;
		if (beat < 0) {
			turn--;
			beat = beats.length - 1;
		}
		return (turn * 64 + beat) * 64 + blinkAt(t) + 1;
	}

	/** Le battement que désigne un {@link #jump}. */
	static int beatOf(long jump) {
		return (int) (jump >> 6 & 63);
	}

	/** Le clignotement que désigne un {@link #jump} ; -1 : aucun. */
	static int blinkOf(long jump) {
		return (int) (jump & 63) - 1;
	}

	private double shown(double time) {
		double cycle = cycle(time);
		double t = time - cycle * duration;
		int index = beatAt(t);
		if (index < 0) {
			Beat last = beats[beats.length - 1];
			return last.shown + last.rate * (t + duration - last.start) + (cycle - 1) * duration;
		}
		Beat beat = beats[index];
		double shown = beat.shown + beat.rate * (t - beat.start) + cycle * duration;
		return loop ? shown : Math.clamp(shown, 0, duration);
	}

	EndermanPose at(double time) {
		double shown = shown(time);
		EndermanPose pose = gesture.apply(shown);
		if (limbs > 0) {
			shift(pose, time, shown, HEAD_LEAD, EndermanPart.NECK, EndermanPart.HEAD, EndermanPart.JAW);
			shift(pose, time, shown, ARM_LAG, EndermanPart.LEFT_ARM, EndermanPart.RIGHT_ARM);
			shift(pose, time, shown, FOREARM_LAG, EndermanPart.LEFT_FOREARM, EndermanPart.RIGHT_FOREARM);
		}
		double cycle = cycle(time);
		double t = time - cycle * duration;
		int beat = beatAt(t);
		int blink = blinkAt(t);
		double[] root = pose.get(EndermanPart.ROOT);
		root[EndermanPose.X] += beats[beat < 0 ? beats.length - 1 : beat].side + (blink < 0 ? 0 : blinks[blink].x);
		root[EndermanPose.Z] += speed * (time - shown) + (blink < 0 ? 0 : blinks[blink].z);
		return pose;
	}

	private void shift(EndermanPose pose, double time, double shown, double lag, EndermanPart... parts) {
		double other = shown(time - lag * limbs);
		if (Math.abs(other - shown) > 1.0E-6) {
			EndermanPose late = gesture.apply(other);
			for (EndermanPart part : parts) {
				pose.take(part, late);
			}
		}
	}
}
