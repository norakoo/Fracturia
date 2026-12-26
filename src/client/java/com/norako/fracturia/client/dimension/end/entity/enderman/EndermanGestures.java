package com.norako.fracturia.client.dimension.end.entity.enderman;

import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.bump;
import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.key;
import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.smooth;
import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.wave;
import static java.lang.Math.PI;
import static java.lang.Math.max;
import static java.lang.Math.pow;
import static java.lang.Math.sin;

import org.joml.Matrix3d;
import org.joml.Vector3d;

/** Les mouvements continus de l'Enderman. Ses saccades, ajoutées ensuite, sont dans {@link EndermanMotions}. Temps en secondes. */
final class EndermanGestures {
	private EndermanGestures() {
	}

	/** Un clignement d'yeux à chaque instant donné : 1 ouverts, 0,05 fermés. */
	private static double blink(double time, double... at) {
		double closed = 0;
		for (double start : at) {
			closed = max(closed, Math.exp(-pow((time - start - 0.09) / 0.065, 4)));
		}
		return 1 - 0.95 * closed;
	}

	// ---- Repos : droit, immobile. Il ne fait presque rien, et c'est ce qui dérange.

	static final double CALM_TIME = 8.0;
	private static final double[] LOOKS = {1.5, -1, 2.35, 0, 4.6, 1, 5.5, 0};
	private static final Curve CALM_NECK = Curve.of(key(0, 8, 0, 0), key(1.7, 8, 0, 0), key(2.6, 5, 27, 4), key(3.4, 5, 27, 4),
		key(4.15, 11, 2, 27), key(5.7, 11, 2, 29), key(6.5, 8, 0, 0), key(CALM_TIME, 8, 0, 0));

	static final EndermanGesture CALM = new EndermanGesture(CALM_TIME, true, 1, EndermanGestures::calm);

	private static Stance calm(double t) {
		double period = CALM_TIME;
		double breath = wave(t, period, 2, 0);
		double sway = wave(t, period, 1, 0);
		double raise = smooth(t, 4.3, 4.9) * (1 - smooth(t, 5.6, 6.2));
		double iris = 0;
		double before = 0;
		for (int i = 0; i < LOOKS.length; i += 2) {
			iris += (LOOKS[i + 1] - before) * smooth(t, LOOKS[i], LOOKS[i] + 0.07);
			before = LOOKS[i + 1];
		}
		double[] neck = CALM_NECK.at(t);
		return new Stance().hips(0.55 * sway, 0, 0)
			.torso(2.2 + breath, 1.2 * wave(t, period, 1, 0.1), -0.9 * sway)
			.neck(neck[0] + 0.8 * wave(t, period, 2, -0.1), neck[1], neck[2])
			.leftArm(1 + 1.4 * wave(t, period, 2, -0.1), 3 + 0.8 * breath, 7 + 1.5 * wave(t, period, 2, -0.2), 0)
			.rightArm(1 + 1.4 * wave(t, period, 2, -0.14) + 15 * raise, 3 + 0.8 * breath + 2 * raise, 8 + 1.5 * wave(t, period, 2, -0.24) + 46 * raise, -10 * raise)
			.eyes(iris, blink(t, 1.35, 4.0, 6.6), 1).breath(breath);
	}

	// ---- Marche : des échasses. Le buste glisse, la tête reste braquée, les bras pendent.

	static final double WALK_TIME = 1.2;
	private static final double WALK_STRIDE = 12;
	private static final double WALK_STANCE = 0.5;

	static final EndermanGesture WALK = new EndermanGesture(WALK_TIME, true, 1, EndermanGestures::walk);

	/** Le pied recule avec le sol, puis revient au ras du sol. */
	private static double step(double phase, double stride, double stance) {
		double u = phase - Math.floor(phase);
		if (u < stance) {
			return -stride + 2 * stride * u / stance;
		}
		double v = (u - stance) / (1 - stance);
		double push = 2 * stride / stance * (1 - stance) * 0.55;
		return stride - 2 * stride * v * v * (3 - 2 * v) + (2 * v * v * v - 3 * v * v + v) * push + (v * v * v - v * v) * push;
	}

	private static double walkLift(double phase) {
		double u = phase - Math.floor(phase);
		return u > WALK_STANCE ? 1.1 * pow(sin(PI * (u - WALK_STANCE) / (1 - WALK_STANCE)), 2) : 0;
	}

	private static Stance walk(double t) {
		double period = WALK_TIME;
		double u = t / period;
		double twist = sin(2 * PI * (u + 0.25));
		return new Stance().hips(1.1 * sin(2 * PI * (u - 0.05)), 0, 0)
			.torso(6 + 0.9 * wave(t, period, 2, 0.1), 6.5 * twist, 1.6 * wave(t, period, 1, 0))
			.neck(7 - 0.9 * wave(t, period, 2, 0.05), -6.5 * twist, -1.6 * wave(t, period, 1, 0) - 1.2 * wave(t, period, 1, 0.1))
			.leftArm(1 + 11 * wave(t, period, 1, 0.72), 3 + 0.8 * wave(t, period, 2, 0.72), 9 + 5 * wave(t, period, 1, 0.64), 0)
			.rightArm(1 + 11 * wave(t, period, 1, 0.22), 3 + 0.8 * wave(t, period, 2, 0.22), 9 + 5 * wave(t, period, 1, 0.14), 0)
			.leftFoot(step(u, WALK_STRIDE, WALK_STANCE), 0.5, walkLift(u))
			.rightFoot(step(u + 0.5, WALK_STRIDE, WALK_STANCE), 0.5, walkLift(u + 0.5));
	}

	// ---- Avec un bloc dans les mains.

	static final EndermanGesture CARRY = new EndermanGesture(WALK_TIME, true, 1, EndermanGestures::carry, (pose, t, stance) ->
		hold(pose, 0.7 * wave(t, WALK_TIME, 1, 0.05), 2.2 + 0.35 * wave(t, WALK_TIME, 2, -0.1), -15.2, 2.5 * wave(t, WALK_TIME, 1, 0.1)));

	private static Stance carry(double t) {
		Stance stance = walk(t);
		stance.values[Stance.TORSO] = 4 + 0.7 * wave(t, WALK_TIME, 2, 0.1);
		stance.values[Stance.NECK] = 17 - 0.8 * wave(t, WALK_TIME, 2, 0.05);
		stance.values[Stance.NECK + 2] = 11 + 1.5 * wave(t, WALK_TIME, 1, 0.1);
		return stance;
	}

	static final double GAZE_TIME = 6.0;
	private static final Curve GAZE_ROLL = Curve.line(0, 26, 2.6, 27, 3.1, -20, 5.4, -22, GAZE_TIME, 26);

	/** Il contemple son bloc, tête penchée d'un côté puis de l'autre. */
	static final EndermanGesture GAZE = new EndermanGesture(GAZE_TIME, true, 1.3, EndermanGestures::gaze, (pose, t, stance) ->
		hold(pose, 0, 2.2 + 0.4 * wave(t, GAZE_TIME, 2, -0.1), -15.2, 5 * Math.signum(stance.values[Stance.NECK + 2]) * smooth(Math.abs(stance.values[Stance.NECK + 2]), 0, 20)));

	private static Stance gaze(double t) {
		double breath = wave(t, GAZE_TIME, 2, 0);
		return new Stance().torso(3.5 + breath, 0, 0).neck(19 + wave(t, GAZE_TIME, 2, -0.1), 0, GAZE_ROLL.value(t))
			.eyes(wave(t, GAZE_TIME, 1, 0) > 0 ? 1 : -1, blink(t, 1.2, 4.4), 1).breath(breath);
	}

	/** Garde son bloc pendant un mouvement fait pour des mains vides. {@code claw} : le bras qui frappe (1 droit, -1 gauche, 0 aucun), l'autre tient seul. */
	static void keepBlock(EndermanPose pose, int claw) {
		hold(pose, 3.5 * claw, claw == 0 ? 2.2 : 3.5, claw == 0 ? -15.2 : -13, 0, claw);
	}

	/** Tient le bloc devant son buste, une main de chaque côté. */
	private static void hold(EndermanPose pose, double x, double y, double z, double roll) {
		hold(pose, x, y, z, roll, 0);
	}

	private static void hold(EndermanPose pose, double x, double y, double z, double roll, int claw) {
		pose.set(EndermanPart.BLOCK, 0, 0, roll, x, y - 3, z + 17);
		double[] torso = pose.get(EndermanPart.TORSO);
		Matrix3d turn = EndermanPose.rotation(torso);
		Matrix3d tilt = new Matrix3d().rotateZ(Math.toRadians(roll));
		for (int side = -1; side <= 1; side += 2) {
			if (side == -claw) {
				continue;
			}
			Vector3d hand = tilt.transform(new Vector3d(side * 5, 1.5, -0.5)).add(x, y, z);
			pose.reach(side > 0, turn.transform(hand).add(torso[EndermanPose.X], torso[EndermanPose.Y] - 28, torso[EndermanPose.Z]), 1);
		}
	}

	// ---- Ramasser : il se casse en deux à la taille, jambes raides, comme une charnière.

	static final double GRAB_TIME = 3.2;
	private static final double GRIP = 1.05;
	static final double LIFT = 1.3;
	private static final Curve GRAB_BODY = Curve.of(key(0, 2.2, 0), key(0.15, 1, -0.2), key(0.95, 82, 6.5), key(LIFT, 84, 6.8),
		key(2.05, -1, -0.3), key(2.45, 3.5, 0), key(GRAB_TIME, 3.5, 0));
	private static final Curve GRAB_NECK = Curve.of(key(0, 8, 0, 0), key(0.2, 16, 0, 0), key(0.95, -46, 0, 0), key(LIFT, -40, 0, 0),
		key(2.0, 14, 0, 3), key(2.45, 19, 0, 26), key(GRAB_TIME, 19, 0, 27));
	private static final Curve GRAB_IRIS = Curve.line(0, 0, 2.4, 0, 2.5, -1, 2.8, -1, 2.95, 1, GRAB_TIME, 1);

	static final EndermanGesture GRAB = new EndermanGesture(GRAB_TIME, false, 1.3, EndermanGestures::grab, EndermanGestures::gripBlock);

	private static Stance grab(double t) {
		double[] body = GRAB_BODY.at(t);
		double spread = 1.2 + 0.6 * smooth(t, 0, 0.35);
		return new Stance().hips(0, 0, body[1]).torso(body[0], 0, 0).neck(GRAB_NECK.at(t))
			.leftFoot(-1, spread, 0).rightFoot(1.2, spread, 0).eyes(GRAB_IRIS.value(t), blink(t, 2.05), 1);
	}

	private static void gripBlock(EndermanPose pose, double t, Stance stance) {
		double[] torso = pose.get(EndermanPart.TORSO);
		Matrix3d turn = EndermanPose.rotation(torso);
		Vector3d base = new Vector3d(torso[EndermanPose.X], torso[EndermanPose.Y] - 28, torso[EndermanPose.Z]);
		double raised = smooth(t, LIFT, 2.1);
		double size = 1 - 0.5 * smooth(t, LIFT + 0.05, 1.95);
		Vector3d held = turn.transform(new Vector3d(0, 2.2, -15.2)).add(base);
		Vector3d block = new Vector3d(0, -8, -21).lerp(held, raised);
		block.z -= 7 * sin(PI * raised);
		// Le bloc résiste un peu avant de céder.
		block.x += 0.5 * bump(t, LIFT, 0.1) * sin(t * 75);

		Vector3d place = new Matrix3d(turn).transpose().transform(new Vector3d(block).sub(base)).sub(0, 3, -17);
		pose.set(EndermanPart.BLOCK, -stance.values[Stance.TORSO] * (1 - raised), 0, 5 * smooth(t, 2.2, 2.6), place.x, place.y, place.z);
		pose.setScale(EndermanPart.BLOCK, size);

		double grip = smooth(t, 0.25, GRIP);
		double open = 1 - smooth(t, 0.7, GRIP);
		for (int side = -1; side <= 1; side += 2) {
			pose.reach(side > 0, new Vector3d(block).add(side * (8 * size + 1 + 5 * open), 1.5 - 7 * open, -0.5 + 3 * open), grip);
		}
	}

	// ---- Colère : il se fige, penche la tête, grandit bras ouverts, puis sa mâchoire se décroche.

	static final double RAGE_TIME = 3.8;
	static final double SCREAM_START = 1.75;
	static final double SCREAM_END = 2.95;
	private static final Curve RAGE_BODY = Curve.line(0, 2.2, 0.9, 2, 1.6, -15, 1.84, 21, 2.2, 17, SCREAM_END, 19, 3.3, 8, RAGE_TIME, 7);
	private static final Curve RAGE_NECK = Curve.of(key(0, 8, -30, 0), key(0.45, 8, -30, 0), key(0.72, 9, 0, 0), key(0.85, 9, 0, 0),
		key(1.4, 13, 0, 24), key(1.6, 22, 0, 20), key(1.84, -22, 0, 0), key(2.3, -17, 0, -5), key(SCREAM_END, -19, 0, 4),
		key(3.35, 8, 0, -17), key(RAGE_TIME, 9, 0, -19));
	private static final Curve RAGE_ARMS = Curve.of(key(0, 1, 3, 8), key(0.8, 1, 3, 8), key(1.6, -20, 30, 16), key(1.84, -34, 46, 44),
		key(2.4, -28, 42, 54), key(SCREAM_END, -30, 44, 50), key(3.5, 3, 9, 20), key(RAGE_TIME, 3, 8, 20));
	private static final Curve RAGE_MOUTH = Curve.line(0, 0, 1.35, 0, 1.65, 0.18, 1.8, 1.35, 2.2, 1.15, SCREAM_END, 1.2, 3.3, 0.22, RAGE_TIME, 0.2);
	private static final Curve RAGE_IRIS = Curve.line(0, -1, 0.3, -1, 0.36, 1, 0.6, 1, 0.72, 0, RAGE_TIME, 0);

	static final EndermanGesture RAGE = new EndermanGesture(RAGE_TIME, false, 1.5, EndermanGestures::rage, (pose, t, stance) ->
		tremble(pose, t, smooth(t, SCREAM_START, SCREAM_START + 0.12) * (1 - smooth(t, SCREAM_END - 0.15, SCREAM_END + 0.1)), 2.4, 0.8, 1.6));

	private static Stance rage(double t) {
		double stride = smooth(t, 1.12, 1.42);
		double wide = 5.5 * stride;
		double lift = pow(sin(PI * stride), 2);
		double[] arms = RAGE_ARMS.at(t);
		return new Stance().hips(0, 0, (0.2 + wide * 0.45) / 2).torso(RAGE_BODY.value(t), 0, 0).neck(RAGE_NECK.at(t)).mouth(RAGE_MOUTH.value(t))
			.leftArm(arms[0], arms[1], arms[2], 0).rightArm(arms[0], arms[1] * 1.04, arms[2] * 1.06, 0)
			.leftFoot(-1 - wide * 0.55, 1.2 + 1.6 * stride, 0).rightFoot(1.2 + wide, 1.2 + 1.6 * stride, 0.8 * lift)
			.eyes(RAGE_IRIS.value(t), 1, 1 + 0.8 * smooth(t, 1.7, 1.85) - 0.1 * smooth(t, 3, 3.4));
	}

	/** Tout le haut du corps vibre pendant un cri. */
	private static void tremble(EndermanPose pose, double t, double strength, double neck, double torso, double arms) {
		if (strength > 0) {
			shiver(pose.get(EndermanPart.NECK), t, strength * neck, 120);
			shiver(pose.get(EndermanPart.TORSO), t, strength * torso, 106);
			shiver(pose.get(EndermanPart.LEFT_ARM), t, strength * arms, 108);
			shiver(pose.get(EndermanPart.RIGHT_ARM), t, strength * arms, 105);
			shiver(pose.get(EndermanPart.LEFT_FOREARM), t, strength * 3, 106);
			shiver(pose.get(EndermanPart.RIGHT_FOREARM), t, strength * 3, 103);
		}
	}

	private static void shiver(double[] part, double t, double strength, double seed) {
		part[0] += strength * noise(t, 61, seed);
		part[1] += strength * noise(t, 53, seed + 1);
		part[2] += strength * noise(t, 47, seed + 2);
	}

	private static double noise(double t, double speed, double seed) {
		return sin(t * speed + seed) * 0.6 + sin(t * speed * 1.71 + seed * 2) * 0.4;
	}

	// ---- Course : des bonds en ciseaux, jambes raides. Le buste et la tête ne bougent presque pas.

	static final double RUN_TIME = 0.88;
	private static final double RUN_STRIDE = 17;
	private static final double RUN_STANCE = 0.425;

	static final EndermanGesture RUN = new EndermanGesture(RUN_TIME, true, 1, EndermanGestures::run);

	private static double runLift(double phase) {
		double u = phase - Math.floor(phase);
		return u > RUN_STANCE ? 2.6 * pow(max(0, sin(PI * (u - RUN_STANCE) / (1 - RUN_STANCE))), 1.2) : 0;
	}

	private static Stance run(double t) {
		double period = RUN_TIME;
		double u = t / period;
		double twist = sin(2 * PI * (u + 0.25));
		double leap = pow(max(0, Math.cos(4 * PI * (u - RUN_STANCE - 0.0375))), 1.5);
		return new Stance().hips(0.6 * wave(t, period, 1, 0), -4.2 * leap, 0)
			.torso(33 + 1.5 * wave(t, period, 2, 0.1), 8 * twist, 1.5 * wave(t, period, 1, 0))
			.neck(-26 - 1.5 * wave(t, period, 2, 0.05), -8 * twist, -1.5 * wave(t, period, 1, 0)).mouth(0.75 + 0.08 * wave(t, period, 2, 0.2))
			.leftArm(-46 + 6 * wave(t, period, 1, 0.72), 8 + 2.5 * wave(t, period, 2, 0.72), 10 + 8 * wave(t, period, 2, 0.57), 0)
			.rightArm(-46 + 6 * wave(t, period, 1, 0.22), 8 + 2.5 * wave(t, period, 2, 0.22), 10 + 8 * wave(t, period, 2, 0.07), 0)
			.leftFoot(step(u, RUN_STRIDE, RUN_STANCE), 0.3, runLift(u))
			.rightFoot(step(u + 0.5, RUN_STRIDE, RUN_STANCE), 0.3, runLift(u + 0.5)).eyes(0, 1, 1.7);
	}

	// ---- Attaque : une grande lacération, tout le corps part avec le bras droit.

	static final double CLAW_TIME = 1.0;
	static final double IMPACT = 0.25;
	private static final Curve CLAW_BODY = Curve.of(key(0, 0, 13, 0), key(0.03, -6, 12, 0), key(0.13, -44, -3, -5), key(IMPACT, 40, 30, 6),
		key(0.34, 56, 33, 7), key(0.55, 40, 27, 4), key(0.8, 8, 16, 1), key(CLAW_TIME, 0, 13, 0));
	private static final Curve CLAW_NECK = Curve.of(key(0, -4, 0, 7), key(0.13, 4, 40, -6), key(IMPACT, -22, -34, 4), key(0.36, -22, -50, 8),
		key(0.6, -16, -34, 14), key(CLAW_TIME, -4, 0, 7));
	private static final Curve CLAW_ARM = Curve.of(key(0, 8, 9, 30, 0), key(0.03, 30, 14, 36, 0), key(0.13, 168, 38, 48, 0), key(0.19, 150, 20, 34, 0),
		key(IMPACT, 82, -6, 6, 0), key(0.33, 14, -34, 4, 0), key(0.5, -2, -30, 14, 0), key(0.78, 6, 4, 34, 0), key(CLAW_TIME, 8, 9, 30, 0));
	private static final Curve OTHER_ARM = Curve.of(key(0, 8, 9, 30), key(0.13, 38, 26, 44), key(IMPACT, -38, 34, 20), key(0.36, -46, 38, 16),
		key(0.6, -20, 20, 28), key(CLAW_TIME, 8, 9, 30));

	static final EndermanGesture CLAW = new EndermanGesture(CLAW_TIME, false, 2.9, EndermanGestures::claw);

	private static Stance claw(double t) {
		double[] body = CLAW_BODY.at(t);
		double[] arm = CLAW_ARM.at(t);
		double[] other = OTHER_ARM.at(t);
		double lunge = smooth(t, 0.07, 0.24);
		double back = smooth(t, 0.58, 0.92);
		double forward = lunge * (1 - back);
		double lift = pow(sin(PI * lunge), 2) + pow(sin(PI * back), 2);
		double right = 7 - 21 * forward;
		double left = -7 + 14 * forward;
		return new Stance().hips(0, 0, (left + right) / 2).torso(body[1], body[0], body[2]).neck(CLAW_NECK.at(t)).mouth(0.35 + 0.75 * bump(t, 0.27, 0.13))
			.leftArm(other[0], other[1], other[2], 0).rightArm(arm[0], arm[1], arm[2], arm[3])
			.leftFoot(left, 2.4, 0).rightFoot(right, 2.6, 1.5 * lift).eyes(0, 1, 1.6 + 0.3 * bump(t, 0.27, 0.15));
	}

	static final double GUARD_TIME = 2.0;

	/** Entre deux coups, ou quand il vous fixe avant de se jeter sur vous. */
	static final EndermanGesture GUARD = new EndermanGesture(GUARD_TIME, true, 1, t ->
		new Stance().torso(13 + wave(t, GUARD_TIME, 1, 0), 0, 0).neck(-4 - wave(t, GUARD_TIME, 1, 0), 0, 7).mouth(0.35).arms(8, 9, 30)
			.leftFoot(-7, 2.4, 0).rightFoot(7, 2.6, 0).eyes(0, 1, 1.6));

	// ---- Téléportation : il baisse la tête et se dissout ; de l'autre côté il est déjà là, et relève les yeux.

	static final double VANISH_TIME = 0.55;
	static final double ARRIVE_TIME = 1.3;

	private static final EndermanGesture VANISH = new EndermanGesture(VANISH_TIME, false, 2.2, t -> {
		double bow = smooth(t, 0, 0.3);
		return new Stance().torso(2.2 + 5 * bow, 0, 0).neck(8 + 30 * bow, 0, 0).arms(1 + 16 * bow, 3 - 9 * bow, 8 + 20 * bow)
			.eyes(0, 1 - 0.95 * smooth(t, 0.12, 0.28), 1);
	});

	private static final EndermanGesture ARRIVE = new EndermanGesture(ARRIVE_TIME, false, 1.6, t -> {
		double bow = 1 - smooth(t, 0.42, 0.85);
		double close = 1 - smooth(t, 0.3, 0.75);
		return new Stance().torso(2.2 + 7 * bow, 0, 0).neck(8 + 30 * bow, 0, 17 * smooth(t, 0.75, 1.05)).arms(1 + 5 * close, 3 + 7 * close, 8 + 10 * close)
			.eyes(0, smooth(t, 0.38, 0.5), 1 + 0.7 * smooth(t, 0.5, 0.7) - 0.4 * smooth(t, 0.95, 1.25));
	});

	static EndermanPose vanish(double t) {
		return VANISH.at(t).thread(smooth(t, 0.2, VANISH_TIME));
	}

	static EndermanPose arrive(double t) {
		return ARRIVE.at(t).thread(1 - smooth(t, 0, 0.3));
	}

	// ---- Coup reçu : la tête part, le buste suit, les bras fouettent ; puis il revient, tête penchée.

	static final double HURT_TIME = 1.0;
	private static final Curve HURT_BODY = Curve.of(key(0, 2.2, 0, 0), key(0.07, -23, 20, 4), key(0.17, -19, 15, 4.4), key(0.45, 7, -3, 1),
		key(0.7, 2.2, 0, 0), key(HURT_TIME, 2.2, 0, 0));
	private static final Curve HURT_NECK = Curve.of(key(0, 8, 0, 0), key(0.05, -34, 26, -14), key(0.16, -28, 20, -12), key(0.42, 16, -6, 12),
		key(0.7, 9, 0, 12), key(HURT_TIME, 8, 0, 0));
	private static final Curve HURT_ARMS = Curve.of(key(0, 1, 3, 8), key(0.09, 34, 20, 18), key(0.2, 22, 24, 34), key(0.45, -6, 6, 10), key(HURT_TIME, 1, 3, 8));
	private static final Curve HURT_IRIS = Curve.line(0, 0, 0.05, 1, 0.2, 1, 0.32, 0, HURT_TIME, 0);

	static final EndermanGesture HURT = new EndermanGesture(HURT_TIME, false, 2.4, EndermanGestures::hurt);

	private static Stance hurt(double t) {
		double[] body = HURT_BODY.at(t);
		double[] arms = HURT_ARMS.at(t);
		double out = smooth(t, 0.02, 0.14);
		double back = smooth(t, 0.5, 0.8);
		double away = out * (1 - back);
		double lift = pow(sin(PI * out), 2) + pow(sin(PI * back), 2);
		return new Stance().hips(0, 0, body[2]).torso(body[0], body[1], 0).neck(HURT_NECK.at(t)).mouth(0.9 * bump(t, 0.12, 0.11))
			.leftArm(arms[0], arms[1], arms[2], 0).rightArm(arms[0] * 0.7, arms[1] * 1.3, arms[2] * 1.1, 0)
			.leftFoot(-1, 1.2, 0).rightFoot(1.2 + 8 * away, 1.2 + 0.8 * away, 0.8 * lift)
			.eyes(HURT_IRIS.value(t), 1 - 0.8 * bump(t, 0.14, 0.08), 1 + 0.5 * smooth(t, 0.3, 0.45) * (1 - smooth(t, 0.75, 0.95)));
	}

	// ---- Mort : il ne tombe pas. Il se cambre, quitte le sol, hurle, et se referme en un fil d'ombre.

	static final double DEATH_TIME = 2.8;
	private static final Curve DEATH_BODY = Curve.of(key(0, 2.2, 0), key(0.09, -20, 10), key(0.32, 12, -3), key(0.55, 9, 0), key(1.15, -27, 0),
		key(1.9, -31, 0), key(2.25, -6, 0), key(DEATH_TIME, 2, 0));
	private static final Curve DEATH_NECK = Curve.of(key(0, 8, 0, 0), key(0.08, -30, 16, -8), key(0.34, 26, -4, 8), key(0.6, 24, 0, 4),
		key(1.1, -32, 0, 0), key(1.9, -38, 0, 0), key(2.25, 18, 0, 0), key(DEATH_TIME, 24, 0, 0));
	private static final Curve DEATH_ARMS = Curve.of(key(0, 1, 3, 8), key(0.12, 26, 16, 20), key(0.4, 2, 2, 8), key(0.65, 2, 3, 8), key(1.2, -34, 38, 12),
		key(1.9, -42, 52, 20), key(2.2, 20, 2, 40), key(DEATH_TIME, 24, -4, 44));
	private static final Curve DEATH_MOUTH = Curve.line(0, 0, 0.1, 0.7, 0.3, 0.15, 0.9, 0.1, 1.15, 1.25, 1.85, 1.3, 2.15, 0.1, DEATH_TIME, 0);

	static final EndermanGesture DEATH = new EndermanGesture(DEATH_TIME, false, 1.7, EndermanGestures::death, (pose, t, stance) ->
		tremble(pose, t, smooth(t, 1.05, 1.2) * (1 - smooth(t, 1.8, 2.05)), 2, 0.7, 1.5));

	private static Stance death(double t) {
		double fold = smooth(t, 0.3, 1.0);
		double rise = 8 * smooth(t, 0.7, 1.5);
		double drift = 9 * smooth(t, 0.75, 1.5) * (1 - smooth(t, 1.95, 2.3));
		double[] body = DEATH_BODY.at(t);
		double[] arms = DEATH_ARMS.at(t);
		return new Stance().hips(0, 0.1 - rise, -fold).torso(body[0], body[1], 0).neck(DEATH_NECK.at(t)).mouth(DEATH_MOUTH.value(t))
			.leftArm(arms[0], arms[1], arms[2], 0).rightArm(arms[0], arms[1] * 1.05, arms[2], 0)
			.leftFoot(-1 + drift, 1.2 - 0.6 * fold, 0).rightFoot(1.2 + drift * 0.45, 1.2 - 0.6 * fold, 0)
			.eyes(0, 1 - 0.95 * smooth(t, 2.0, 2.25), 1 + 0.8 * smooth(t, 0.95, 1.15));
	}
}
