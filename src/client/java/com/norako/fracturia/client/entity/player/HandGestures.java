package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;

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

	/** Poings en garde, un direct de chaque main, l'épaule engagée. */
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
