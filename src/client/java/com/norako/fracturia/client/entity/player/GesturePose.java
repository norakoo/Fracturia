package com.norako.fracturia.client.entity.player;

import org.joml.Matrix3d;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Une pose d'un geste, comme pour un droitier.
 *
 * @param right comment sa main droite tient l'objet, s'il est libre dans sa main ; sinon l'objet suit simplement le bras
 * @param left  de même pour sa main gauche
 */
record GesturePose(PlayerPose body, @Nullable Hold right, @Nullable Hold left) {
	/** Un objet libre : où sa main le serre, vers où il pointe, vers où regarde son tranchant. */
	record Hold(Vector3d point, Vector3d direction, Vector3d edge) {
		Hold towards(Hold to, double amount) {
			Quaterniond from = turn();
			Quaterniond turn = from.slerp(to.turn(), amount, new Quaterniond());
			return new Hold(point.lerp(to.point, amount, new Vector3d()), turn.transform(new Vector3d(1, 0, 0)), turn.transform(new Vector3d(0, 1, 0)));
		}

		private Quaterniond turn() {
			return new Quaterniond().setFromNormalized(new HeldShape.Grip(point, direction, edge).axes());
		}
	}

	GesturePose(PlayerPose body) {
		this(body, null, null);
	}

	/**
	 * De combien l'objet s'écarte de la façon dont le jeu le tient, vu depuis le coude.
	 *
	 * @param leftArm  le bras qui le tient dans le geste
	 * @param mirrored vrai pour un gaucher : tout est inversé
	 */
	@Nullable Matrix4d shift(boolean leftArm, boolean mirrored, HeldShape shape) {
		Hold hold = leftArm ? left : right;
		if (hold == null) {
			return null;
		}
		Matrix4d elbow = body.place()[(leftArm ? PlayerJoint.LEFT_FOREARM : PlayerJoint.RIGHT_FOREARM).ordinal()].invert();
		Vector3d point = elbow.transformPosition(new Vector3d(hold.point));
		Vector3d direction = elbow.transformDirection(new Vector3d(hold.direction));
		Vector3d edge = elbow.transformDirection(new Vector3d(hold.edge));
		if (mirrored) {
			point.x = -point.x;
			direction.x = -direction.x;
			edge.x = -edge.x;
		}
		HeldShape.Grip usual = shape.grip(leftArm != mirrored);
		Matrix3d turn = new HeldShape.Grip(point, direction, edge).axes().mul(usual.axes().transpose());
		Vector3d move = point.sub(turn.transform(new Vector3d(usual.point())));
		return new Matrix4d().translation(move).mul(new Matrix4d(turn));
	}
}
