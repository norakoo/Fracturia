package com.norako.fracturia.client.dimension.end.entity.enderman;

import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.key;
import static com.norako.fracturia.client.dimension.end.entity.enderman.Curve.smooth;

import org.joml.Matrix3d;
import org.joml.Vector3d;

/** Poser un bloc : il se casse en deux à la taille, jambes raides, le lâche au sol, se relève les mains vides et le regarde. */
final class EndermanPlacing {
	static final double TIME = 3.2;
	private static final double RELEASE = 1.23;
	private static final double RISE = 1.3;

	private static final Curve BODY = Curve.of(key(0, 3.5, 0), key(0.15, 1, -0.2), key(0.95, 82, 6.5), key(RISE, 84, 6.8),
		key(2.05, -1, -0.3), key(2.45, 3.5, 0), key(TIME, 3.5, 0));
	private static final Curve NECK = Curve.of(key(0, 19, 0, 26), key(0.2, 22, 0, 10), key(0.95, -46, 0, 0), key(RISE, -40, 0, 0),
		key(2.0, 30, 0, 0), key(2.45, 32, 0, -24), key(TIME, 30, 0, -26));

	static final EndermanGesture GESTURE = new EndermanGesture(TIME, false, 1.3, EndermanPlacing::stance, EndermanPlacing::lowerBlock);

	private EndermanPlacing() {
	}

	private static Stance stance(double t) {
		double[] body = BODY.at(t);
		double spread = 1.2 + 0.6 * smooth(t, 0, 0.35);
		return new Stance().hips(0, 0, body[1]).torso(body[0], 0, 0).neck(NECK.at(t)).leftFoot(-1, spread, 0).rightFoot(1.2, spread, 0);
	}

	private static void lowerBlock(EndermanPose pose, double t, Stance stance) {
		double[] torso = pose.get(EndermanPart.TORSO);
		Matrix3d turn = EndermanPose.rotation(torso);
		Vector3d base = new Vector3d(torso[EndermanPose.X], torso[EndermanPose.Y] - 28, torso[EndermanPose.Z]);
		double lowered = smooth(t, 0.25, 1.0);
		// À peine plus petit que le vrai bloc, qui le recouvre donc en apparaissant.
		double size = 0.5 + 0.495 * lowered;
		Vector3d block = turn.transform(new Vector3d(0, 2.2, -15.2)).add(base).lerp(new Vector3d(0, -8, -21), lowered);

		Vector3d place = new Matrix3d(turn).transpose().transform(new Vector3d(block).sub(base)).sub(0, 3, -17);
		pose.set(EndermanPart.BLOCK, -stance.values[Stance.TORSO] * lowered, 0, 0, place.x, place.y, place.z);
		pose.setScale(EndermanPart.BLOCK, size);

		double grip = 1 - smooth(t, RISE, RISE + 0.3);
		double open = 4 * smooth(t, RELEASE, RISE);
		for (int side = -1; side <= 1; side += 2) {
			pose.reach(side > 0, new Vector3d(block).add(side * (8 * size + 1 + open), 1.5 - open, -0.5), grip);
		}
	}

	/** Fait tourner le bloc sur lui-même, autour de son axe vertical. */
	static void spinBlock(EndermanPose pose, double degrees) {
		Vector3d turned = EndermanPose.rotation(pose.get(EndermanPart.BLOCK)).rotateY(Math.toRadians(degrees)).getEulerAnglesZYX(new Vector3d());
		pose.set(EndermanPart.BLOCK, Math.toDegrees(turned.x), Math.toDegrees(turned.y), Math.toDegrees(turned.z));
	}
}
