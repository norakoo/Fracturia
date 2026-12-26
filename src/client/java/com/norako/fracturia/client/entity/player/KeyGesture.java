package com.norako.fracturia.client.entity.player;

import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Un geste décrit par des poses clés, qui coulent de l'une à l'autre et recommencent sans fin. Une valeur absente, null, coule
 * directement de la pose d'avant à celle d'après.
 */
class KeyGesture implements Gesture {
	/** Les hanches partent avant le reste du corps, la main libre suit avec un peu de retard, en secondes. */
	private static final double HIPS_LEAD = 0.035;
	private static final double CHEST_LEAD = 0.02;
	private static final double HAND_LAG = 0.05;
	/** Part de la rotation du corps prise par le bassin ; la taille fait le reste. */
	private static final double HIPS_SHARE = 0.38;
	private static final double WAIST_SHARE = 0.68;
	/** Une jambe tendue garde un pli à peine visible. */
	private static final double LONGEST_LEG = 11.93;

	private final Track hips;
	private final Track chest;
	private final Track hand;
	private final Track head;
	private final Track feet;
	private final Track arm;
	private final Track point;
	private final Track direction;
	private final Track edge;
	private boolean free;

	KeyGesture(double period) {
		hips = new Track(period, 0, 0.9, 0);
		chest = new Track(period, 6, 0, 0);
		hand = new Track(period, 6.4, -13.2, -1.5);
		head = new Track(period, 0, 0, 0);
		feet = new Track(period, -2.6, 0, 2.6, 0);
		arm = new Track(period, 0, 0, 0, 1, -2, 0);
		point = new Track(period, -6, -14, -4);
		direction = new Track(period, -0.1, -0.55, -0.85);
		edge = new Track(period, 0, 0.3, -1);
	}

	static double[] v(double... values) {
		return values;
	}

	private static void add(double time, double @Nullable [][] values, Track... tracks) {
		for (int i = 0; i < values.length; i++) {
			if (values[i] != null) {
				tracks[i].add(time, values[i]);
			}
		}
	}

	/**
	 * Tout sauf le bras droit : bassin (déplacement), corps (rotation), main gauche (position), tête (rotation), pieds (avance
	 * et hauteur du gauche, puis du droit).
	 */
	KeyGesture body(double time, double @Nullable []... values) {
		add(time, values, hips, chest, hand, head, feet);
		return this;
	}

	/** Bras droit d'un objet fixé dans la main : rotation de l'épaule (quaternion x y z w), pli du coude, torsion du poignet. */
	KeyGesture arm(double time, double... values) {
		arm.add(time, values);
		return this;
	}

	/** Bras droit d'un objet libre : la main (position), vers où pointe l'objet, vers où regarde son tranchant. */
	KeyGesture free(double time, double @Nullable []... values) {
		add(time, values, point, direction, edge);
		free = true;
		return this;
	}

	static Vector3d vector(double[] values) {
		return new Vector3d(values[0], values[1], values[2]);
	}

	/** La main gauche, telle que demandée par les poses clés. */
	Vector3d hand(double time) {
		return vector(hand.at(time - HAND_LAG));
	}

	/** Où l'objet libre est tenu, avant de savoir si le bras est assez long. */
	GesturePose.Hold wanted(double time) {
		return new GesturePose.Hold(vector(point.at(time)), vector(direction.at(time)).normalize(), vector(edge.at(time)));
	}

	/** Le corps et la main gauche. */
	PlayerPose stand(double time) {
		double[] h = hips.at(time + HIPS_LEAD);
		double[] c = chest.at(time + CHEST_LEAD);
		double[] look = head.at(time);
		double[] step = feet.at(time);
		PlayerPose pose = new PlayerPose().turn(PlayerJoint.HIPS, HIPS_SHARE * c[0], HIPS_SHARE * c[1], 0.3 * c[2])
			.turn(PlayerJoint.CHEST, WAIST_SHARE * c[0], WAIST_SHARE * c[1], c[2])
			.aimHead(look[0], look[1], look[2]);
		double leftZ = 0.5 * step[0];
		double rightZ = 0.5 * step[2];
		double middle = (leftZ + rightZ) / 2;
		double x = 0.6 * h[0];
		double z = middle + 0.4 * (h[2] - middle);
		// Les genoux plient à peine : le bassin reste aussi haut que ses deux jambes le permettent.
		double y = Math.max(-9, Math.max(lowest(pose, PlayerJoint.LEFT_LEG, 2.9 - x, leftZ - z, step[1]), lowest(pose, PlayerJoint.RIGHT_LEG, -2.8 - x, rightZ - z, step[3])));
		pose.moveHips(x, y + 0.05 * Math.clamp(h[1], 0, 4) + 0.45 * Math.max(0, h[1] - 4.4), z)
			.foot(true, 2.9, leftZ, step[1], 8, 0)
			.foot(false, 2.8, rightZ, step[3], 18, 0);
		pose.reach(true, hand(time), null);
		return pose;
	}

	/** À quelle hauteur doit être le bassin pour que ce pied touche le sol, la jambe presque tendue. */
	private static double lowest(PlayerPose pose, PlayerJoint leg, double x, double z, double lift) {
		Vector3d hip = pose.get(PlayerJoint.HIPS).transform(new Vector3d(leg.x, leg.y, leg.z));
		double dx = x - hip.x;
		double dz = z - hip.z;
		double heel = Math.max(0, 2 * Math.abs(dz) / 12 - 0.25);
		return -lift - heel - hip.y + 12 - Math.sqrt(Math.max(4, LONGEST_LEG * LONGEST_LEG - dx * dx - dz * dz));
	}

	/** Place le bras droit comme demandé par les poses clés. */
	final GesturePose take(PlayerPose pose, GesturePose.Hold wanted) {
		Vector3d reached = pose.reach(false, wanted.point(), null);
		return new GesturePose(pose, new GesturePose.Hold(reached, wanted.direction(), wanted.edge()), null);
	}

	final void swingArm(PlayerPose pose, double time) {
		double[] a = arm.at(time);
		pose.get(PlayerJoint.RIGHT_ARM).set(new Quaterniond(a[0], a[1], a[2], a[3]).normalize());
		pose.get(PlayerJoint.RIGHT_FOREARM).set(PlayerPose.rotation(Math.min(-2, a[4]), 0, 0).mul(PlayerPose.rotation(0, a[5], 0)));
	}

	@Override
	public GesturePose at(double time) {
		PlayerPose pose = stand(time);
		if (free) {
			return take(pose, wanted(time));
		}
		swingArm(pose, time);
		return new GesturePose(pose);
	}
}
