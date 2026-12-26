package com.norako.fracturia.client.entity.player;

import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Une pose complète du joueur. Comme dans le modèle du jeu : 16 pixels par bloc, y vers le bas, il regarde vers les z négatifs,
 * sa gauche est vers les x positifs. Le sol est à 0. Les angles sont en degrés.
 */
final class PlayerPose {
	/** De la hanche au genou, et du genou à la semelle. */
	private static final double HALF_LEG = 6.0;
	private static final double LEG = 2 * HALF_LEG;
	/** Demi-longueur du pied, et hauteur dont la semelle peut se décoller sans qu'on le voie. */
	private static final double HALF_FOOT = 2.0;
	private static final double SOLE_MARGIN = 0.25;

	/** Le corps, morceau par morceau : son articulation, puis son premier coin et le coin opposé. */
	private record Piece(PlayerJoint joint, double x, double y, double z, double toX, double toY, double toZ) {
	}

	private static final Piece[] PIECES = {
		new Piece(PlayerJoint.HEAD, -4, -8, -4, 4, 0, 4),
		new Piece(PlayerJoint.CHEST, -4, -8, -2, 4, 2, 2),
		new Piece(PlayerJoint.HIPS, -4, -6, -2, 4, 0, 2),
		new Piece(PlayerJoint.RIGHT_ARM, -2, -2, -2, 1, 6, 2),
		new Piece(PlayerJoint.RIGHT_FOREARM, -2, -2, -2, 1, 6, 2),
		new Piece(PlayerJoint.LEFT_ARM, -1, -2, -2, 2, 6, 2),
		new Piece(PlayerJoint.LEFT_FOREARM, -1, -2, -2, 2, 6, 2),
		new Piece(PlayerJoint.RIGHT_LEG, -2, 0, -2, 2, 8, 2),
		new Piece(PlayerJoint.RIGHT_SHIN, -2, -2, -2, 2, 6, 2),
		new Piece(PlayerJoint.LEFT_LEG, -2, 0, -2, 2, 8, 2),
		new Piece(PlayerJoint.LEFT_SHIN, -2, -2, -2, 2, 6, 2)
	};

	private final Quaterniond[] rotations = new Quaterniond[PlayerJoint.COUNT];
	/** Déplacement du bassin. */
	final Vector3d hips = new Vector3d();

	PlayerPose() {
		for (int i = 0; i < rotations.length; i++) {
			rotations[i] = new Quaterniond();
		}
	}

	PlayerPose copy() {
		PlayerPose copy = new PlayerPose();
		for (int i = 0; i < rotations.length; i++) {
			copy.rotations[i].set(rotations[i]);
		}
		copy.hips.set(hips);
		return copy;
	}

	static Quaterniond rotation(double x, double y, double z) {
		return new Quaterniond().rotationZYX(Math.toRadians(z), Math.toRadians(y), Math.toRadians(x));
	}

	Quaterniond get(PlayerJoint joint) {
		return rotations[joint.ordinal()];
	}

	PlayerPose turn(PlayerJoint joint, double x, double y, double z) {
		get(joint).set(rotation(x, y, z));
		return this;
	}

	PlayerPose moveHips(double x, double y, double z) {
		hips.set(x, y, z);
		return this;
	}

	/** La tête garde cette direction, quoi que fasse le corps. */
	PlayerPose aimHead(double x, double y, double z) {
		get(PlayerJoint.HEAD).set(new Quaterniond(get(PlayerJoint.HIPS)).mul(get(PlayerJoint.CHEST)).conjugate().mul(rotation(x, y, z)));
		return this;
	}

	/**
	 * @param forward vers l'avant
	 * @param out     écarté du corps
	 * @param bend    pli du coude
	 * @param twist   tourné vers l'intérieur
	 */
	PlayerPose arm(boolean left, double forward, double out, double bend, double twist) {
		int side = left ? 1 : -1;
		turn(left ? PlayerJoint.LEFT_ARM : PlayerJoint.RIGHT_ARM, -forward, side * twist, -side * out);
		return turn(left ? PlayerJoint.LEFT_FOREARM : PlayerJoint.RIGHT_FOREARM, -bend, 0, 0);
	}

	/** Comme {@link #arm}, pour une jambe qui ne touche pas le sol. */
	PlayerPose leg(boolean left, double forward, double out, double bend) {
		turn(left ? PlayerJoint.LEFT_LEG : PlayerJoint.RIGHT_LEG, -forward, 0, left ? -out : out);
		return turn(left ? PlayerJoint.LEFT_SHIN : PlayerJoint.RIGHT_SHIN, bend, 0, 0);
	}

	/**
	 * Pose un pied à un endroit : la hanche et le genou trouvent seuls leur angle.
	 *
	 * @param x      écart depuis le milieu du corps
	 * @param height hauteur de la semelle
	 * @param out    pointe du pied tournée vers l'extérieur
	 * @param soft   plus il est grand, plus la jambe se tend en douceur
	 */
	PlayerPose foot(boolean left, double x, double z, double height, double out, double soft) {
		int side = left ? 1 : -1;
		PlayerJoint leg = left ? PlayerJoint.LEFT_LEG : PlayerJoint.RIGHT_LEG;
		Quaterniond hipsTurn = get(PlayerJoint.HIPS);
		Vector3d hip = hipsTurn.transform(new Vector3d(leg.x, leg.y, leg.z)).add(PlayerJoint.HIPS.x, PlayerJoint.HIPS.y, PlayerJoint.HIPS.z).add(hips);
		Quaterniond footTurn = rotation(0, -side * out, 0);
		double tilt = 0;
		double thigh = 0;
		double knee = 0;
		double roll = 0;
		// Un pied penché touche le sol par le talon ou par la pointe : quelques passes suffisent pour trouver sa hauteur.
		for (int i = 0; i < 6; i++) {
			double heel = Math.max(0, HALF_FOOT * Math.abs(Math.sin(tilt)) - SOLE_MARGIN);
			Vector3d way = footTurn.transformInverse(new Vector3d(side * x, -height - heel, z).sub(hip));
			double down = Math.max(way.y, 0.1);
			double drop = Math.hypot(way.x, down);
			double length = reach(Math.hypot(drop, way.z), soft);
			knee = 2 * Math.acos(length / LEG);
			thigh = Math.atan2(way.z, drop) - knee / 2;
			tilt = thigh + knee;
			roll = -Math.atan2(way.x, down);
		}
		get(leg).set(new Quaterniond(hipsTurn).conjugate().mul(footTurn).mul(rotation(Math.toDegrees(thigh), 0, Math.toDegrees(roll))));
		return turn(left ? PlayerJoint.LEFT_SHIN : PlayerJoint.RIGHT_SHIN, Math.toDegrees(knee), 0, 0);
	}

	private static double reach(double length, double soft) {
		double reach = soft > 0 && length >= LEG - soft ? LEG - soft * Math.exp(-(length - LEG + soft) / soft) : length;
		return Math.min(LEG - 0.03, reach);
	}

	/** La pose à mi-chemin d'une autre : 0, celle-ci ; 1, l'autre. */
	PlayerPose blend(PlayerPose to, double amount) {
		if (amount <= 0) {
			return this;
		}
		if (amount >= 1) {
			return to;
		}
		PlayerPose pose = new PlayerPose();
		for (int i = 0; i < rotations.length; i++) {
			rotations[i].slerp(to.rotations[i], amount, pose.rotations[i]);
		}
		hips.lerp(to.hips, amount, pose.hips);
		return pose;
	}

	/** Où est chaque articulation. */
	Matrix4d[] place() {
		Matrix4d[] places = new Matrix4d[PlayerJoint.COUNT];
		for (PlayerJoint joint : PlayerJoint.ALL) {
			Matrix4d place = joint.parent == null ? new Matrix4d().translate(hips) : new Matrix4d(places[joint.parent.ordinal()]);
			places[joint.ordinal()] = place.translate(joint.x, joint.y, joint.z).rotate(get(joint));
		}
		return places;
	}

	/** De combien le point le plus bas du corps passe sous le sol. */
	double depthUnderground() {
		Matrix4d[] places = place();
		double depth = 0;
		Vector3d corner = new Vector3d();
		for (Piece piece : PIECES) {
			for (int i = 0; i < 8; i++) {
				corner.set((i & 1) == 0 ? piece.x : piece.toX, (i & 2) == 0 ? piece.y : piece.toY, (i & 4) == 0 ? piece.z : piece.toZ);
				depth = Math.max(depth, places[piece.joint.ordinal()].transformPosition(corner).y);
			}
		}
		return depth;
	}
}
