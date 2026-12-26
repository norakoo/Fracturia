package com.norako.fracturia.client.dimension.end.entity.enderman;

import org.joml.Matrix3d;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3d;

/** Une pose complète : pour chaque pièce, sa rotation (degrés), son décalage (pixels) et sa taille. */
final class EndermanPose {
	static final int PITCH = 0;
	static final int YAW = 1;
	static final int ROLL = 2;
	static final int X = 3;
	static final int Y = 4;
	static final int Z = 5;
	static final int WIDTH = 6;
	static final int HEIGHT = 7;
	static final int DEPTH = 8;

	private static final double GROUND = 23.0;
	private static final double UPPER_ARM = 13.0;
	private static final double FOREARM = 15.0;

	private final double[][] parts;

	EndermanPose() {
		parts = new double[EndermanPart.COUNT][];
		for (int i = 0; i < parts.length; i++) {
			parts[i] = new double[]{0, 0, 0, 0, 0, 0, 1, 1, 1};
		}
		setScale(EndermanPart.JAW, 0.875);
		setScale(EndermanPart.BLOCK, 0.5);
	}

	private EndermanPose(double[][] parts) {
		this.parts = parts;
	}

	EndermanPose copy() {
		double[][] copy = new double[parts.length][];
		for (int i = 0; i < parts.length; i++) {
			copy[i] = parts[i].clone();
		}
		return new EndermanPose(copy);
	}

	double[] get(EndermanPart part) {
		return parts[part.ordinal()];
	}

	/** Rotation, puis au besoin décalage. */
	void set(EndermanPart part, double... values) {
		System.arraycopy(values, 0, get(part), 0, values.length);
	}

	void setScale(EndermanPart part, double scale) {
		double[] values = get(part);
		values[WIDTH] = values[HEIGHT] = values[DEPTH] = scale;
	}

	void take(EndermanPart part, EndermanPose from) {
		System.arraycopy(from.get(part), 0, get(part), 0, 9);
	}

	/** La même pose, gauche et droite échangées. */
	EndermanPose mirrored() {
		EndermanPose mirrored = copy();
		for (EndermanPart part : EndermanPart.ALL) {
			double[] values = mirrored.get(part);
			System.arraycopy(get(part.mirrored()), 0, values, 0, 9);
			values[YAW] = -values[YAW];
			values[ROLL] = -values[ROLL];
			values[X] = -values[X];
		}
		return mirrored;
	}

	/** Où se trouve un point d'une pièce, dans le modèle. */
	Vector3d locate(EndermanPart part, double x, double y, double z) {
		Vector3d point = new Vector3d(x, y, z);
		for (EndermanPart at = part; at != null; at = at.parent) {
			double[] values = get(at);
			point.mul(values[WIDTH], values[HEIGHT], values[DEPTH]);
			rotation(values).transform(point);
			point.add(at.pivot[0] + values[X], at.pivot[1] + values[Y], at.pivot[2] + values[Z]);
		}
		return point;
	}

	static Matrix3d rotation(double[] values) {
		return new Matrix3d().rotationZYX(Math.toRadians(values[ROLL]), Math.toRadians(values[YAW]), Math.toRadians(values[PITCH]));
	}

	/** La place de chaque pièce, après {@code base}. */
	Matrix4f[] matrices(Matrix4f base) {
		Matrix4d[] all = new Matrix4d[parts.length];
		Matrix4f[] result = new Matrix4f[parts.length];
		for (EndermanPart part : EndermanPart.ALL) {
			double[] values = get(part);
			Matrix4d matrix = part.parent == null ? new Matrix4d(base) : new Matrix4d(all[part.parent.ordinal()]);
			matrix.translate(part.pivot[0] + values[X], part.pivot[1] + values[Y], part.pivot[2] + values[Z])
				.rotateZYX(Math.toRadians(values[ROLL]), Math.toRadians(values[YAW]), Math.toRadians(values[PITCH]))
				.scale(values[WIDTH], values[HEIGHT], values[DEPTH]);
			all[part.ordinal()] = matrix;
			result[part.ordinal()] = new Matrix4f(matrix);
		}
		return result;
	}

	/** Pose la main d'un bras sur un point du corps : le coude trouve seul son angle. */
	void reach(boolean left, Vector3d goal, double strength) {
		double[] torso = get(EndermanPart.TORSO);
		EndermanPart arm = left ? EndermanPart.LEFT_ARM : EndermanPart.RIGHT_ARM;
		EndermanPart forearm = left ? EndermanPart.LEFT_FOREARM : EndermanPart.RIGHT_FOREARM;
		Vector3d aim = new Vector3d(goal).sub(torso[X], torso[Y] + EndermanPart.TORSO.pivot[1], torso[Z]);
		rotation(torso).transpose().transform(aim).sub(arm.pivot[0], arm.pivot[1], arm.pivot[2]);

		double flat = -Math.hypot(aim.x, aim.z);
		double forward = Curve.smooth(Math.abs(aim.z), 4, 12);
		double roll = Math.toDegrees(Math.atan2(-aim.x, Math.max(aim.y, 4))) * (1 - forward);
		double yaw = flat == 0 ? 0 : Math.toDegrees(Math.asin(aim.x / flat)) * forward;
		double depth = forward < 1 ? aim.z : flat;
		double length = Math.clamp(Math.hypot(aim.y, depth), 3, 27.95);
		double cos = (UPPER_ARM * UPPER_ARM + FOREARM * FOREARM - length * length) / (2 * UPPER_ARM * FOREARM);
		double elbow = Math.toDegrees(Math.acos(Math.clamp(cos, -1, 1)));
		double shoulder = Math.toDegrees(Math.asin(Math.min(1, FOREARM * Math.sin(Math.toRadians(elbow)) / length)));
		blend(arm, strength, Math.toDegrees(Math.atan2(depth, aim.y)) + shoulder, yaw, roll);
		blend(forearm, strength, elbow - 180, 0, 0);
	}

	private void blend(EndermanPart part, double strength, double... rotation) {
		double[] values = get(part);
		for (int i = 0; i < 3; i++) {
			values[i] = values[i] * (1 - strength) + rotation[i] * strength;
		}
	}

	/** La main ne traverse pas le sol : le coude plie juste ce qu'il faut. */
	void keepHandsAboveGround() {
		keepAboveGround(EndermanPart.LEFT_FOREARM);
		keepAboveGround(EndermanPart.RIGHT_FOREARM);
	}

	private void keepAboveGround(EndermanPart forearm) {
		double[] values = get(forearm);
		double start = values[PITCH];
		if (depth(forearm) <= 0) {
			return;
		}
		double low = 0;
		double high = 0;
		for (int bend = 5; bend < 150; bend += 5) {
			values[PITCH] = start - bend;
			if (depth(forearm) <= 0) {
				high = bend;
				break;
			}
		}
		for (int i = 0; i < 14; i++) {
			double middle = (low + high) / 2;
			values[PITCH] = start - middle;
			if (depth(forearm) > 0) {
				low = middle;
			} else {
				high = middle;
			}
		}
		values[PITCH] = start - high;
	}

	private double depth(EndermanPart forearm) {
		return locate(forearm, 0, 15, 0).y - GROUND;
	}

	/** Aucun pied sous le sol. */
	void keepFeetAboveGround() {
		double lowest = Math.max(locate(EndermanPart.LEFT_LEG, 0, 30, 0).y, locate(EndermanPart.RIGHT_LEG, 0, 30, 0).y);
		get(EndermanPart.ROOT)[Y] -= Math.max(0, lowest - 24);
	}

	/** De 0, entier, à 1 : il s'étire et s'affine jusqu'à n'être plus qu'un fil. */
	EndermanPose thread(double amount) {
		double[] root = get(EndermanPart.ROOT);
		double width = Math.max(0.025, Math.pow(1 - amount, 1.5));
		root[YAW] += 38 * amount * amount;
		root[Y] -= 10 * amount * amount;
		root[WIDTH] = root[DEPTH] = width;
		root[HEIGHT] = 1 + 0.9 * amount * amount;
		return this;
	}
}
