package com.norako.fracturia.client.dimension.end.entity.enderman;

/** Ce que l'on demande au corps à un instant : des consignes simples, dont on tire la pose complète. */
final class Stance {
	static final int HIPS = 0;
	static final int TORSO = 3;
	static final int NECK = 6;
	static final int MOUTH = 9;
	static final int LEFT_ARM = 10;
	static final int RIGHT_ARM = 14;
	/** Les pieds et les yeux obéissent tout de suite ; tout ce qui précède a de l'inertie. */
	static final int LEFT_FOOT = 18;
	static final int RIGHT_FOOT = 22;
	static final int EYES = 26;
	static final int BREATH = 29;
	static final int SIZE = 30;

	private static final double LEG = 30;

	final double[] values;

	Stance() {
		this(new double[SIZE]);
		leftArm(0, 3, 8, 0).rightArm(0, 3, 8, 0).leftFoot(-1, 1.2, 0).rightFoot(1.2, 1.2, 0).eyes(0, 1, 1);
	}

	Stance(double[] values) {
		this.values = values;
	}

	private Stance put(int at, double... numbers) {
		System.arraycopy(numbers, 0, values, at, numbers.length);
		return this;
	}

	/** Décalage des hanches. Les jambes, toujours tendues, règlent leur hauteur ; {@code lift} négatif : il quitte le sol. */
	Stance hips(double x, double lift, double z) {
		return put(HIPS, x, lift, z);
	}

	Stance torso(double pitch, double yaw, double roll) {
		return put(TORSO, pitch, yaw, roll);
	}

	Stance neck(double pitch, double yaw, double roll) {
		return put(NECK, pitch, yaw, roll);
	}

	Stance neck(double[] angles) {
		return neck(angles[0], angles[1], angles[2]);
	}

	/** 0 : fermée ; 1 : grande ouverte. */
	Stance mouth(double open) {
		return put(MOUTH, open);
	}

	Stance leftArm(double pitch, double spread, double elbow, double twist) {
		return put(LEFT_ARM, pitch, spread, elbow, twist);
	}

	Stance rightArm(double pitch, double spread, double elbow, double twist) {
		return put(RIGHT_ARM, pitch, spread, elbow, twist);
	}

	Stance arms(double pitch, double spread, double elbow) {
		return leftArm(pitch, spread, elbow, 0).rightArm(pitch, spread, elbow, 0);
	}

	/** @param lift de combien la hanche remonte la jambe */
	Stance leftFoot(double z, double spread, double lift) {
		return put(LEFT_FOOT, z, 0, spread, lift);
	}

	Stance rightFoot(double z, double spread, double lift) {
		return put(RIGHT_FOOT, z, 0, spread, lift);
	}

	/** @param iris de -1 à 1 ; @param open paupières, de 0 à 1 ; @param tall hauteur de l'œil */
	Stance eyes(double iris, double open, double tall) {
		return put(EYES, iris, open, tall);
	}

	Stance breath(double amount) {
		return put(BREATH, amount);
	}

	/** La pose qui obéit à ces consignes, avant les retouches et la protection des mains. */
	EndermanPose pose() {
		double[] v = values;
		double hipX = v[HIPS];
		double hipY = Math.min(standing(LEFT_FOOT, 1), standing(RIGHT_FOOT, -1)) + Math.min(0, v[HIPS + 1]);
		double hipZ = v[HIPS + 2];

		EndermanPose pose = new EndermanPose();
		pose.set(EndermanPart.TORSO, v[TORSO], v[TORSO + 1], v[TORSO + 2], hipX, hipY, hipZ, 1 + 0.012 * v[BREATH], 1, 1 + 0.03 * v[BREATH]);
		pose.set(EndermanPart.NECK, v[NECK], v[NECK + 1], v[NECK + 2]);
		pose.set(EndermanPart.HEAD, -15 * v[MOUTH], 0, 0, 0, -3.4 * v[MOUTH], 0);
		pose.set(EndermanPart.JAW, 9 * v[MOUTH], 0, 0, 0, 0.9 * v[MOUTH], -0.2 * v[MOUTH]);
		arm(pose, EndermanPart.LEFT_ARM, EndermanPart.LEFT_FOREARM, LEFT_ARM, 1);
		arm(pose, EndermanPart.RIGHT_ARM, EndermanPart.RIGHT_FOREARM, RIGHT_ARM, -1);
		leg(pose, EndermanPart.LEFT_LEG, LEFT_FOOT, 1, hipX, hipY, hipZ);
		leg(pose, EndermanPart.RIGHT_LEG, RIGHT_FOOT, -1, hipX, hipY, hipZ);
		double height = Math.max(0.06, v[EYES + 1]) * v[EYES + 2];
		double iris = Math.clamp(v[EYES], -1, 1);
		pose.get(EndermanPart.LEFT_EYE)[EndermanPose.HEIGHT] = height;
		pose.get(EndermanPart.RIGHT_EYE)[EndermanPose.HEIGHT] = height;
		pose.get(EndermanPart.LEFT_IRIS)[EndermanPose.X] = iris;
		pose.get(EndermanPart.RIGHT_IRIS)[EndermanPose.X] = iris;
		return pose;
	}

	private void arm(EndermanPose pose, EndermanPart arm, EndermanPart forearm, int at, int side) {
		pose.set(arm, -values[at], side * values[at + 3], -side * values[at + 1]);
		pose.set(forearm, -values[at + 2], 0, 0);
	}

	/** De combien les hanches descendent pour que cette jambe, tendue, touche juste le sol. */
	private double standing(int foot, int side) {
		double reach = (values[foot] - values[HIPS + 2]) / LEG;
		double across = side * values[foot + 2] - values[HIPS];
		return LEG * (1 - Math.sqrt(1 - Math.min(0.9, reach * reach)) * Math.cos(Math.atan2(across, LEG))) + values[foot + 3];
	}

	/** Une jambe raide, jamais pliée : un seul angle, vers l'endroit du pied. */
	private void leg(EndermanPose pose, EndermanPart leg, int foot, int side, double hipX, double hipY, double hipZ) {
		double pitch = Math.asin(Math.clamp((values[foot] - hipZ) / LEG, -0.95, 0.95));
		double roll = -Math.atan2(side * values[foot + 2] - hipX, LEG);
		pose.set(leg, Math.toDegrees(pitch), 0, Math.toDegrees(roll), hipX, hipY - values[foot + 3], hipZ);
	}
}
