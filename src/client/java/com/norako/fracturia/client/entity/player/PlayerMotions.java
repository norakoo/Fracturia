package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.Curve.smooth;
import static com.norako.fracturia.client.entity.player.Curve.wave;

/**
 * Tous les déplacements du joueur. Les pas se comptent en cycles, un cycle valant deux pas : le pied gauche se pose à 0, le droit
 * à un demi. Le reste se compte en secondes.
 */
final class PlayerMotions {
	/** Durée d'un tour complet au repos, regards compris. */
	static final double IDLE_TIME = 6.0;
	/** Une réception de saut, une réception de grande chute. */
	static final double LANDING_TIME = 0.6;
	static final double CRASH_TIME = 1.45;
	/** Durée d'un saut normal. */
	static final double JUMP_TIME = 0.6;
	/** Pendant un bond, une jambe passe devant l'autre entre ces deux instants. */
	private static final double CROSS_START = 0.17;
	private static final double CROSS_END = 0.45;

	/** Part du cycle où un pied reste au sol, et de combien il recule pendant ce temps, de part et d'autre du corps. */
	private static final double WALK_GROUNDED = 0.5;
	private static final double WALK_REACH = 8.0;
	private static final double RUN_GROUNDED = 0.36;
	private static final double RUN_REACH = 8.64;
	private static final double SNEAK_GROUNDED = 0.62;
	private static final double SNEAK_REACH = 4.96;

	/** Tête (x y z) : il jette un œil d'un côté, de l'autre, puis baisse les yeux vers sa main. */
	private static final Curve GLANCES = Curve.of(key(0, 0, 0, 0), key(1, 0, 0, 0), key(1.35, 4, 27, 3), key(2.3, 4, 27, 3), key(2.75, -3, -12, -2),
		key(3.4, -3, -14, -2), key(3.8, 2, 0, 0), key(4.2, 20, -14, -5), key(5, 20, -14, -5), key(5.45, 0, 0, 0), key(IDLE_TIME, 0, 0, 0));

	private static final KeyPoses JUMP = new KeyPoses(
		key(0,  0, 0.2, 0,  5, 0, 0,  4, 0, 0,  -6, 0, 0,  -28, 10, 18, 0,  -28, 10, 18, 0,  2, 2, 5,  -4, 2, 6),
		key(0.10,  0, -0.2, 0,  3, 0, 0,  -6, 0, 0,  -9, 0, 0,  62, 24, 34, 0,  48, 26, 30, 0,  16, 3, 26,  -12, 3, 14),
		key(0.28,  0, 0, 0,  7, 0, 0,  4, 0, 0,  2, 0, 0,  48, 44, 42, 0,  36, 46, 40, 0,  66, 5, 88,  8, 5, 60),
		key(0.45,  0, 0, 0,  5, 0, 0,  5, 0, 0,  12, 0, 0,  14, 52, 30, 0,  8, 54, 28, 0,  34, 4, 44,  12, 4, 30),
		key(0.60,  0, 0.4, 0,  4, 0, 0,  2, 0, 0,  6, 0, 0,  -6, 34, 34, 0,  -8, 32, 34, 0,  10, 3, 14,  2, 3, 12));

	private static final KeyPoses LEAP = new KeyPoses(
		key(0,  0, 0.3, -0.8,  12, 8, 0,  7, -14, 0,  -15, 6, 0,  -46, 8, 72, 10,  52, 8, 92, 10,  62, 2, 86,  -30, 2, 16),
		key(0.12,  0, 0, -0.8,  9, 10, 0,  2, -22, 0,  -8, 12, 0,  -58, 14, 48, 8,  66, 12, 80, 10,  82, 2, 80,  -42, 2, 26),
		key(0.32,  0, 0, -0.8,  12, 9, 0,  5, -19, 0,  -12, 10, 0,  -42, 28, 40, 4,  50, 24, 64, 8,  74, 2, 52,  -34, 2, 46),
		key(0.50,  0, 0.1, -0.8,  12, 7, 0,  9, -15, 0,  -14, 8, 0,  -28, 20, 60, 8,  38, 16, 76, 10,  54, 2, 30,  -26, 2, 66),
		key(0.60,  0, 0.5, -0.8,  13, 9, 0,  9, -18, 0,  -14, 9, 0,  -34, 10, 76, 12,  44, 9, 92, 12,  46, 2, 18,  -22, 2, 62));

	/** Hauteur du bassin, son recul, sa rotation, buste (x y), tête. */
	private static final Curve CRASH_BODY = Curve.of(key(0, 0.4, 0, 8, 6, 0, 20), key(0.09, 5.9, 1.6, 30, 30, -12, 30), key(0.17, 6.3, 1.8, 34, 36, -16, 38),
		key(0.5, 6.1, 1.7, 32, 33, -14, 30), key(0.7, 5.3, 1.5, 29, 27, -9, 8), key(1.02, 1.6, 0.4, 9, 8, -2, 2), key(1.2, 0, 0, 1, 0, 0, -2),
		key(CRASH_TIME, 0.07, 0, 0, 1.4, 0, 0));
	/** Bras droit puis gauche : avant, écart, coude. */
	private static final Curve CRASH_ARMS = Curve.of(key(0, -10, 70, 30, -10, 72, 30), key(0.09, 66, 10, 26, -28, 50, 24), key(0.17, 70, 5, 22, -50, 34, 20),
		key(0.5, 68, 5, 24, -46, 32, 22), key(0.7, 56, 8, 26, -30, 22, 30), key(1.02, 8, 12, 28, -8, 12, 24), key(1.2, -4, 8, 12, -5, 8, 12),
		key(CRASH_TIME, 1, 6, 13, 1, 6, 14));

	/** Où est un pied : son avance, et sa hauteur. */
	private record Step(double forward, double height) {
	}

	private PlayerMotions() {
	}

	/** Une onde d'un cycle, décalée. */
	private static double swing(double cycle, double shift) {
		return Math.cos(2 * Math.PI * (cycle - shift));
	}

	/** Une onde de deux tours par cycle : ce qui se répète à chaque pas. */
	private static double beat(double cycle, double shift) {
		return Math.cos(4 * Math.PI * (cycle - shift));
	}

	private static double sway(double cycle, double shift) {
		return Math.sin(2 * Math.PI * (cycle - shift));
	}

	/** Le pied recule avec le sol, puis repasse devant. @param early en dessous de 1, le talon monte tôt */
	private static Step step(double cycle, double grounded, double reach, double lift, double early) {
		double u = cycle - Math.floor(cycle);
		if (u < grounded) {
			return new Step(-reach + 2 * reach * u / grounded, 0);
		}
		double v = (u - grounded) / (1 - grounded);
		return new Step(reach - 2 * reach * v * v * (3 - 2 * v), lift * Math.pow(Math.max(0, Math.sin(Math.PI * Math.pow(v, early))), 1.25));
	}

	/** Comme {@link #step}, mais le pied quitte le sol et s'y repose sans à-coup, à la vitesse du sol. */
	private static Step softStep(double cycle, double grounded, double reach, double lift) {
		double u = cycle - Math.floor(cycle);
		if (u < grounded) {
			return new Step(-reach + 2 * reach * u / grounded, 0);
		}
		double v = (u - grounded) / (1 - grounded);
		double slope = 2 * reach / grounded * (1 - grounded);
		double forward = reach - 2 * reach * v * v * (3 - 2 * v) + slope * (v * (1 - v) * (1 - v) + v * v * (v - 1));
		return new Step(forward, lift * Math.pow(Math.max(0, Math.sin(Math.PI * Math.pow(v, 0.9))), 1.6));
	}

	/** Il respire et change de jambe d'appui. @param glances vrai s'il regarde autour de lui */
	static PlayerPose idle(double time, boolean glances) {
		double t = time % IDLE_TIME;
		double breath = wave(t, 3);
		double lean = Math.tanh(2.2 * wave(t - 0.18, IDLE_TIME)) / 0.976;
		double hand = glances ? smooth(t, 3.75, 4.25) * (1 - smooth(t, 5, 5.5)) : 0;
		double[] look = glances ? GLANCES.at(t) : new double[3];
		double drift = wave(t - 0.27, 3);
		return new PlayerPose().moveHips(0.8 * lean, 0.07 - 0.05 * breath, 0)
			.turn(PlayerJoint.HIPS, 0, 2 * lean, 2.6 * lean)
			.turn(PlayerJoint.CHEST, 1.4 + 1.5 * breath, -3 * lean + 0.16 * look[1], -4.2 * lean)
			.aimHead(look[0] - 0.6 * breath, look[1], look[2] - lean)
			.foot(true, 2.5, -0.9, 0, 9, 0)
			.foot(false, 2.5, 0.9, 0, 12, 0)
			.arm(true, 1 + 2 * drift, 6 + 1.4 * breath, 13 + 3 * drift, 0)
			.arm(false, -1 + 2 * drift + 19 * hand, 6 + 1.4 * breath - hand, 14 + 3 * drift + 77 * hand + 3 * hand * Math.sin(t * 9), 24 * hand);
	}

	static PlayerPose walk(double cycle) {
		double turn = swing(cycle, 0.03);
		PlayerPose pose = new PlayerPose().moveHips(0.6 * sway(cycle, -0.01), 0.95 + 0.62 * beat(cycle, 0.03), 0)
			.turn(PlayerJoint.HIPS, 3, 7 * turn, 1.6 * sway(cycle, 0.01))
			.turn(PlayerJoint.CHEST, 2 + 0.9 * beat(cycle, 0.13), -14 * swing(cycle, 0.07), -2.2 * sway(cycle, 0.05))
			.aimHead(0.6 + 0.8 * beat(cycle, 0.18), -1.2 * turn, 0.7 * sway(cycle, 0.12));
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? -1 : 1;
			Step step = softStep(left ? cycle : cycle + 0.5, WALK_GROUNDED, WALK_REACH, 2.6);
			pose.foot(left, 1.8, step.forward, step.height, 4, 0.7);
			pose.arm(left, 2 + 22 * way * swing(cycle, 0.07), 5 + beat(cycle, 0.12), 17 + 10 * way * swing(cycle, 0.17), 5);
		}
		return pose;
	}

	static PlayerPose run(double cycle) {
		double turn = swing(cycle, 0);
		PlayerPose pose = new PlayerPose().moveHips(0.5 * sway(cycle, -0.05), 1.75 + 1.15 * beat(cycle, 0.2), -0.8)
			.turn(PlayerJoint.HIPS, 13, 13 * turn, 2 * sway(cycle, 0))
			.turn(PlayerJoint.CHEST, 10 + 3 * beat(cycle, 0.28), -27 * swing(cycle, 0.03), -3 * sway(cycle, 0.03))
			.aimHead(3 + 2 * beat(cycle, 0.3), -2 * turn, 1.5 * sway(cycle, 0.1));
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? -1 : 1;
			Step step = step(left ? cycle : cycle + 0.5, RUN_GROUNDED, RUN_REACH, 5.2, 0.8);
			pose.foot(left, 1.55, step.forward - 1.2, step.height, 1, 0);
			pose.arm(left, 2 + 50 * way * swing(cycle, 0.04), 8, 82 + 20 * way * swing(cycle, 0.12), 13);
		}
		return pose;
	}

	/** Ramassé sur lui-même, un pied devant, la garde à demi levée. */
	static PlayerPose crouch(double time) {
		double breath = wave(time, 2.4);
		double slow = wave(time, 4.8);
		double drift = wave(time - 0.24, 2.4);
		return new PlayerPose().moveHips(0.2 * slow, 4.5 + 0.2 * breath, 1.6)
			.turn(PlayerJoint.HIPS, 17, -9, 0)
			.turn(PlayerJoint.CHEST, 17 + 1.4 * breath, -3, 0)
			.aimHead(1, 14 * Math.tanh(2 * slow), 0)
			.foot(true, 2.6, 3.4, 0, 12, 0)
			.foot(false, 2.5, -2.4, 0, 5, 0)
			.arm(true, 16 + 2 * drift, 9 + breath, 52 + 3 * drift, 16)
			.arm(false, 26 + 2 * drift, 8 + breath, 60 + 3 * drift, 20);
	}

	static PlayerPose sneak(double cycle) {
		double turn = swing(cycle, 0.03);
		PlayerPose pose = new PlayerPose().moveHips(0.75 * sway(cycle, 0.03), 4.4 + 0.35 * beat(cycle, 0.08), 1.2)
			.turn(PlayerJoint.HIPS, 17, 8 * turn, 2 * sway(cycle, 0))
			.turn(PlayerJoint.CHEST, 17 + 1.5 * beat(cycle, 0.15), -13 * swing(cycle, 0.06), -3 * sway(cycle, 0.04))
			.aimHead(2, 0, sway(cycle, 0.1));
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? -1 : 1;
			Step step = step(left ? cycle : cycle + 0.5, SNEAK_GROUNDED, SNEAK_REACH, 2.2, 0.95);
			pose.foot(left, 2, step.forward + 0.2, step.height, 4, 0);
			pose.arm(left, 22 + 13 * way * swing(cycle, 0.06), 8, 52 + 8 * way * swing(cycle, 0.15), 17);
		}
		return pose;
	}

	/** Un saut sur place. @param time temps depuis l'impulsion */
	static PlayerPose jump(double time) {
		return JUMP.at(time);
	}

	/** Un bond pris en avançant : la jambe gauche part devant, puis les deux se croisent en l'air et il retombe sur la droite. */
	static PlayerPose leap(double time) {
		PlayerPose pose = LEAP.at(time);
		return pose.blend(pose.mirror(), smooth(time, CROSS_START, CROSS_END));
	}

	/** Une longue chute : il bat des bras et des jambes. */
	static PlayerPose fall(double time) {
		double w = time * 2 * Math.PI * 1.55;
		double pitch = Math.sin(w * 1.3);
		double yaw = Math.sin(w * 0.9 + 1);
		double roll = Math.sin(w * 0.7 + 2);
		return new PlayerPose()
			.turn(PlayerJoint.HIPS, 17 + 3 * pitch, 5 * yaw, 6 * roll)
			.turn(PlayerJoint.CHEST, 4 + 4 * yaw, -6 * roll, -5 * pitch)
			.aimHead(24 + 4 * yaw, 6 * roll, 3 * pitch)
			.arm(true, 35 * Math.cos(w) + 10, 82 + 22 * Math.sin(w), 34 + 16 * Math.sin(w + 1), 0)
			.arm(false, 35 * Math.cos(w + 2.4) + 10, 82 + 22 * Math.sin(w + 2.4), 34 + 16 * Math.sin(w + 3.4), 0)
			.leg(true, 22 + 30 * Math.sin(w * 0.85), 7, 44 + 26 * Math.sin(w * 0.85 - 1.2))
			.leg(false, 12 - 30 * Math.sin(w * 0.85), 7, 48 - 26 * Math.sin(w * 0.85 - 1.2));
	}

	/** Les jambes encaissent, se détendent un peu trop, puis se calent. @param depth de combien il s'enfonce, en pixels */
	static PlayerPose land(double time, double depth) {
		double[] v = Curve.of(key(0, 0.4, 4, 2, -8, 30, 34), key(0.07, depth, 12, 14, 14, 26, 40), key(0.13, depth * 1.04, 14, 17, 20, 20, 42),
			key(0.32, 0, 3, 0, -6, 10, 16), key(0.44, 0.2, 1, 2, 2, 7, 14), key(LANDING_TIME, 0.07, 0, 1.4, 1, 6, 13)).at(time);
		return new PlayerPose().moveHips(0, v[0], v[1] * 0.09)
			.turn(PlayerJoint.HIPS, v[1], 0, 0)
			.turn(PlayerJoint.CHEST, v[2], 0, 0)
			.aimHead(0.35 * v[2], 0, 0)
			.foot(true, 2.5, -0.9, 0, 9, 0)
			.foot(false, 2.5, 0.9, 0, 12, 0)
			.arm(true, v[3], v[4], v[5], 0)
			.arm(false, v[3], v[4], v[5], 0);
	}

	/** Le choc d'une grande chute : il s'écrase sur ses jambes, une main au sol, puis se redresse. */
	static PlayerPose crash(double time) {
		double[] body = CRASH_BODY.at(time);
		double[] arms = CRASH_ARMS.at(time);
		double stand = smooth(time, 0.75, 1.1);
		return new PlayerPose().moveHips(0, body[0], body[1])
			.turn(PlayerJoint.HIPS, body[2], 0, 0)
			.turn(PlayerJoint.CHEST, body[3], body[4], 0)
			.aimHead(body[5], 0, 0)
			.foot(true, 2.7 - 0.2 * stand, -2.6 + 1.7 * stand, 0, 10, 0)
			.foot(false, 2.7 - 0.2 * stand, 3.2 - 2.3 * stand, 0, 12, 0)
			.arm(false, arms[0], arms[1], arms[2], 0)
			.arm(true, arms[3], arms[4], arms[5], 0);
	}
}
