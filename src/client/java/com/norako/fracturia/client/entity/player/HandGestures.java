package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.KeyGesture.v;

import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Les gestes à mains nues, la pose d'un bloc et la longue-vue. */
final class HandGestures {
	/** Un direct du droit puis un du gauche. */
	static final double JAB_TIME = 0.36;
	/** Le bloc touche sa place, et tout le geste. */
	static final double PLACED_TIME = 0.17;
	private static final double PLACE_TIME = 1.5;

	/** De l'œil à chaque main, le long de la longue-vue, puis vers le bas. */
	private static final double EYEPIECE = 5.4;
	private static final double TUBE = 8.6;

	/** 0 en garde, 1 bras tendu. */
	private static final Curve JAB = Curve.of(key(0, 0), key(0.036, -0.25), key(0.0864, 1), key(0.1152, 1), key(0.2232, 0), key(JAB_TIME, 0));

	private static final Vector3d GUARD_ELBOW = new Vector3d(0.35, 1, 0.3);
	private static final Vector3d PUSHING_ELBOW = new Vector3d(0.4, 1, 0.2);
	private static final Vector3d EATING_ELBOW = new Vector3d(0.9, 0.7, 0.2);
	private static final Vector3d TAPPING_ELBOW = new Vector3d(0.6, 0.8, 0.2);

	/** Main droite (position), hauteur du bassin, buste (x y). */
	private static final Track PUSH = new Track(PLACE_TIME, 0, 0, 0, 0, 0, 0);
	/** Main gauche : elle tape deux fois sur le bloc. */
	private static final Curve TAP = Curve.of(key(0, 3.6, -14.4, -5.4), key(0.195, 3.2, -15, -5), key(0.39, 2.6, -19.2, -7), key(0.48, 2.2, -17.6, -10.8),
		key(0.54, 2.3, -18.6, -9.8), key(0.615, 2.2, -17.6, -10.8), key(0.84, 3.4, -15, -6), key(PLACE_TIME, 3.6, -14.4, -5.4));

	static {
		PUSH.add(0, -4.4, -15.2, -6.6, 1, 9, 8);
		PUSH.add(0.075, -4.8, -15.6, -5.4, 1, 7, 13);
		PUSH.add(0.1725, -1, -14, -11.4, 3.2, 25, -14);
		PUSH.add(0.285, -1, -14, -11.2, 3.1, 24, -13);
		PUSH.add(0.51, -4.2, -14.6, -7, 1.3, 11, 6);
		PUSH.add(0.9, -4.4, -15, -6.6, 1, 9, 8);
	}

	private HandGestures() {
	}

	private static PlayerPose stance(PlayerPose pose) {
		return pose.foot(true, 2.9, -2.6, 0, 6, 0).foot(false, 2.8, 2.6, 0, 18, 0);
	}

	/** Un coup de poing franc, bras au repos avant et après : direct du droit, direct du gauche, crochet du droit. */
	static final KeyGesture PUNCH = new KeyGesture(1.98)
		.body(0, v(0, 0.9, 0), v(2, 0, 0), v(6.4, -13.2, -1.5), v(0, 0), v(-2.2, 0, 2.2, 0))
		.body(0.12, v(0.6, 1, 0.8), v(0, 22, 2), v(4.2, -18.2, -6), v(2, -4), v(-2.6, 0, 3, 0))
		.body(0.24, v(-0.4, 1.6, -2), v(9, -30, -3), v(5.8, -17, -1.6), v(4, 0), v(-5, 0, 3.4, 0.6))
		.body(0.31, v(-0.4, 1.7, -2), v(10, -32, -3), v(5.9, -16.8, -1.4), null, v(-5, 0, 3.4, 0.6))
		.body(0.44, v(0, 1.2, -0.8), v(5, -6, 0), v(6, -15, -2.6), null, v(-3.6, 0.3, 2.6, 0))
		.body(0.64, v(0, 0.9, 0), v(2, 0, 0), v(6.4, -13.2, -1.5), v(0, 0), v(-2.2, 0, 2.2, 0))
		.body(0.71, null, null, v(6.2, -17, -0.8))
		.body(0.76, v(-0.6, 1, 0.8), v(0, -22, -2), null, v(2, 4), v(-2.6, 0, 3, 0))
		.body(0.83, null, null, v(2.4, -20.4, -11.6))
		.body(0.88, v(0.4, 1.6, -2), v(9, 30, 3), null, v(4, 0), v(-4.6, 0, 3.4, 0.6))
		.body(0.9, null, null, v(2.2, -20.4, -11.8))
		.body(0.95, v(0.4, 1.7, -2), v(10, 32, 3), null, null, v(-4.6, 0, 3.4, 0.6))
		.body(1.08, v(0, 1.2, -0.8), v(5, 6, 0), v(5, -17, -6), null, v(-3.4, 0.3, 2.6, 0))
		.body(1.28, v(0, 0.9, 0), v(2, 0, 0), v(6.4, -13.2, -1.5), v(0, 0), v(-2.2, 0, 2.2, 0))
		.body(1.42, v(0.8, 1.1, 0.8), v(-1, 34, 4), v(3.6, -18.4, -6.4), v(2, -5), v(-2.6, 0, 3, 0))
		.body(1.54, v(-0.5, 1.8, -1.6), v(9, -26, -5), v(6.4, -17, -1), v(4, 0), v(-4.8, 0, 3.4, 0.6))
		.body(1.62, v(-0.7, 1.8, -1.6), v(10, -40, -6), v(6.8, -16.6, -0.4), null, v(-4.8, 0, 3.4, 0.6))
		.body(1.78, v(-0.1, 1.2, -0.6), v(5, -10, -1), v(6.2, -14.6, -2), null, v(-3.4, 0.3, 2.6, 0))
		.free(0, v(-6.4, -13.2, -1.5))
		.free(0.12, v(-6.6, -17.6, -0.8))
		.free(0.24, v(-2.2, -20.4, -11.6))
		.free(0.31, v(-2, -20.4, -11.9))
		.free(0.44, v(-5, -17, -6))
		.free(0.64, v(-6.4, -13.2, -1.5))
		.free(0.76, v(-4.2, -18.2, -6))
		.free(0.88, v(-5.8, -17, -1.6))
		.free(1.08, v(-6, -15, -2.6))
		.free(1.28, v(-6.4, -13.2, -1.5))
		.free(1.42, v(-9.8, -18.8, -1))
		.free(1.49, v(-8, -20.6, -7.4))
		.free(1.54, v(-3, -20.8, -10.8))
		.free(1.62, v(1.4, -19.8, -8.6))
		.free(1.78, v(-4, -16.4, -5.4));

	/** Casser un bloc à mains nues : poings en garde, un direct de chaque main, l'épaule engagée. */
	static final Gesture FISTS = time -> {
		double t = time - 2 * JAB_TIME * Math.floor(time / (2 * JAB_TIME));
		double right = t < JAB_TIME ? JAB.at(t)[0] : 0;
		double left = t < JAB_TIME ? 0 : JAB.at(t - JAB_TIME)[0];
		double side = right - left;
		double push = Math.max(0, Math.max(right, left));
		PlayerPose pose = stance(new PlayerPose().moveHips(0.35 * side, 0.5 + 0.5 * push, -0.5 * push)
			.turn(PlayerJoint.HIPS, 5 + 3 * push, -9 * side, 0)
			.turn(PlayerJoint.CHEST, 8 + 5 * push, -20 * side, -2 * side)
			.aimHead(8, 0, 0));
		pose.reach(false, new Vector3d(-3.6 + 1.9 * right, -19.2 + 1.2 * right, -6.2 - 6.6 * right), GUARD_ELBOW);
		pose.reach(true, new Vector3d(3.6 - 1.9 * left, -19.2 + 1.2 * left, -6.6 - 6.2 * left), GUARD_ELBOW);
		return new GesturePose(pose);
	};

	/** Il pousse le bloc en place, puis le tape de l'autre main. */
	static final Gesture PLACE = time -> {
		double[] p = PUSH.at(time);
		PlayerPose pose = stance(new PlayerPose().moveHips(-0.2, 0.45 * p[3], -0.3)
			.turn(PlayerJoint.HIPS, 0.35 * p[4], 0.4 * p[5], 0)
			.turn(PlayerJoint.CHEST, 0.7 * p[4], 0.6 * p[5], 0)
			.aimHead(12, 0, 0));
		pose.reach(false, new Vector3d(p[0], p[1], p[2]), PUSHING_ELBOW);
		pose.reach(true, KeyGesture.vector(TAP.at(time)), TAPPING_ELBOW);
		return new GesturePose(pose);
	};

	/** Il mange, tête penchée vers sa main. */
	static final Gesture EAT = time -> {
		double raised = Curve.smooth(time, 0, 0.3);
		double bite = raised * (0.5 - 0.5 * Math.cos(2 * Math.PI * Math.max(0, time - 0.3) / 0.4));
		PlayerPose pose = PlayerMotions.idle(time, false);
		pose.get(PlayerJoint.CHEST).mul(PlayerPose.rotation(4 * raised + 2 * bite, 4 * raised, 0));
		pose.aimHead(9 * raised + 5 * bite, -6 * raised, 0);
		pose.reach(false, new Vector3d(-5.4 + 3.4 * raised + 0.3 * bite, -13.4 - 8.2 * raised - 0.7 * bite, -4 - 3.2 * raised + 0.8 * bite), EATING_ELBOW);
		return new GesturePose(pose);
	};

	/** Il boit : la tête part en arrière à mesure que la bouteille se vide. */
	static final Gesture DRINK = time -> {
		double raised = Curve.smooth(time, 0, 0.4);
		double tilted = Curve.smooth(time, 0.3, 1.5);
		double gulp = raised * Math.sin(2 * Math.PI * time / 0.36);
		PlayerPose pose = PlayerMotions.idle(time, false);
		pose.get(PlayerJoint.CHEST).mul(PlayerPose.rotation(-3 * raised - 6 * tilted, 3 * raised, 0));
		pose.aimHead(-8 * raised - 16 * tilted + 1.2 * gulp, 0, 0);
		pose.reach(false, new Vector3d(-5.4 + 3.2 * raised, -13.4 - 8.4 * raised - 3 * tilted + 0.15 * gulp, -4 - 3.4 * raised + 0.6 * tilted), EATING_ELBOW);
		return new GesturePose(pose);
	};

	/** Longue-vue levée : {@link #lookThrough} place ensuite les mains devant l'œil. */
	static final Gesture SPYGLASS = time -> {
		PlayerPose pose = PlayerMotions.idle(time, false);
		pose.get(PlayerJoint.CHEST).mul(PlayerPose.rotation(4, -8, 0));
		return new GesturePose(pose);
	};

	/**
	 * Amène la longue-vue à son œil droit, l'autre main sous le tube.
	 *
	 * @param look   son regard
	 * @param raised de 0 à 1 : à quel point elle est levée
	 * @return comment la main droite la tient
	 */
	static GesturePose lookThrough(PlayerPose from, Quaterniond look, double raised) {
		PlayerPose pose = from.copy();
		Matrix4d head = from.place()[PlayerJoint.HEAD.ordinal()];
		Vector3d neck = head.getTranslation(new Vector3d());
		Quaterniond turn = look.mul(from.facing(PlayerJoint.HEAD), new Quaterniond());
		Vector3d eye = turn.transform(new Vector3d(-2, -3.4, -4.6)).add(neck);
		Vector3d ahead = turn.transform(new Vector3d(0, 0, -1));
		Vector3d below = turn.transform(new Vector3d(0, 1, 0));
		Vector3d hand = pose.reach(false, new Vector3d(eye).fma(EYEPIECE, ahead).fma(0.5, below), null);
		pose.reach(true, new Vector3d(eye).fma(TUBE, ahead).fma(1.4, below), null);
		return new GesturePose(from.blend(pose, raised), new GesturePose.Hold(hand, ahead, below.negate()), null);
	}
}
