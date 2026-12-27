package com.norako.fracturia.client.entity.player;

import org.joml.Matrix3d;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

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

	/** De l'épaule au coude, du coude au creux de la main, et longueurs entre lesquelles un bras reste naturel. */
	private static final double HALF_ARM = 4.0;
	static final double FOREARM = 4.8;
	private static final double SHORTEST_ARM = 2.2;
	private static final double LONGEST_ARM = 8.75;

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

	/** Tourne tout le corps sur lui-même, sans changer sa pose, en degrés. */
	PlayerPose spin(double yaw) {
		Quaterniond turn = rotation(0, yaw, 0);
		get(PlayerJoint.HIPS).premul(turn);
		turn.transform(hips);
		return this;
	}

	/** Ses jambes viennent plus ou moins d'une autre pose, de 0 à 1. */
	PlayerPose legsFrom(PlayerPose walking, double amount) {
		if (amount <= 0) {
			return this;
		}
		PlayerPose pose = copy();
		Quaterniond chest = facing(PlayerJoint.CHEST);
		Quaterniond head = facing(PlayerJoint.HEAD);
		for (PlayerJoint joint : new PlayerJoint[] {PlayerJoint.HIPS, PlayerJoint.LEFT_LEG, PlayerJoint.RIGHT_LEG, PlayerJoint.LEFT_SHIN, PlayerJoint.RIGHT_SHIN}) {
			pose.get(joint).slerp(walking.get(joint), amount);
		}
		pose.hips.lerp(walking.hips, amount);
		return pose.face(PlayerJoint.CHEST, chest).face(PlayerJoint.HEAD, head);
	}

	/** Vers où est tournée cette articulation, tout le corps compris. */
	Quaterniond facing(PlayerJoint joint) {
		return joint.parent == null ? new Quaterniond(get(joint)) : facing(joint.parent).mul(get(joint));
	}

	/** Tourne cette articulation dans cette direction, quoi que fasse le reste du corps. */
	PlayerPose face(PlayerJoint joint, Quaterniond direction) {
		get(joint).set(facing(joint.parent).conjugate().mul(direction));
		return this;
	}

	/** La tête garde cette direction, quoi que fasse le corps. */
	PlayerPose aimHead(double x, double y, double z) {
		return face(PlayerJoint.HEAD, rotation(x, y, z));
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

	/**
	 * Amène une main à un endroit : l'épaule et le coude trouvent seuls leur angle.
	 *
	 * @param elbow vers où pointe le coude : x vers l'extérieur ; null pour le laisser suivre la main sans jamais basculer
	 * @return là où la main arrive vraiment, si le bras est trop court
	 */
	Vector3d reach(boolean left, Vector3d target, @Nullable Vector3d elbow) {
		int side = left ? 1 : -1;
		PlayerJoint arm = left ? PlayerJoint.LEFT_ARM : PlayerJoint.RIGHT_ARM;
		Matrix4d chest = place()[PlayerJoint.CHEST.ordinal()];
		Vector3d shoulder = chest.transformPosition(new Vector3d(arm.x, arm.y, arm.z));
		Vector3d way = new Vector3d(target).sub(shoulder);
		double length = Math.clamp(way.length(), SHORTEST_ARM, LONGEST_ARM);
		way.normalize();
		double bend = Math.acos(Math.clamp((length * length - HALF_ARM * HALF_ARM - FOREARM * FOREARM) / (2 * HALF_ARM * FOREARM), -1, 1));
		Vector3d hand = new Vector3d(0, HALF_ARM + FOREARM * Math.cos(bend), -FOREARM * Math.sin(bend)).normalize();
		Vector3d wanted = elbow == null ? restingElbow(side, way) : new Vector3d(side * elbow.x, elbow.y, elbow.z);
		wanted.fma(-wanted.dot(way), way).normalize();
		Vector3d now = new Vector3d(0, 1, 0).fma(-hand.y, hand);
		if (now.length() < 1e-6) {
			now.set(0, 0, 1);
		}
		now.normalize();
		Matrix3d turn = new Matrix3d(way, wanted, new Vector3d(way).cross(wanted)).mul(new Matrix3d(hand, now, new Vector3d(hand).cross(now)).transpose());
		face(arm, new Quaterniond().setFromNormalized(turn));
		turn(left ? PlayerJoint.LEFT_FOREARM : PlayerJoint.RIGHT_FOREARM, -Math.toDegrees(bend), 0, 0);
		return shoulder.fma(length, way);
	}

	/** Le coude naturel : la plus petite rotation depuis un bras à demi levé, coude vers le bas. */
	private static Vector3d restingElbow(int side, Vector3d way) {
		Vector3d usual = new Vector3d(side * 0.8, 0.3, -0.5).normalize();
		Vector3d elbow = new Vector3d(side * 0.1, 0.85, 0.5);
		elbow.fma(-elbow.dot(usual), usual).normalize();
		Vector3d axis = new Vector3d(usual).cross(way);
		Vector3d once = new Vector3d(axis).cross(elbow);
		Vector3d twice = new Vector3d(axis).cross(once);
		return elbow.add(once).fma(1 / (1 + usual.dot(way) + 1e-6), twice);
	}

	/** Où est un objet fixé dans sa main droite. */
	GesturePose.Hold held(HeldShape shape) {
		Matrix4d elbow = place()[PlayerJoint.RIGHT_FOREARM.ordinal()];
		HeldShape.Grip grip = shape.grip(false);
		return new GesturePose.Hold(elbow.transformPosition(new Vector3d(grip.point())), elbow.transformDirection(new Vector3d(grip.direction())),
			elbow.transformDirection(new Vector3d(grip.edge())));
	}

	/** La même pose, gauche et droite inversées. */
	PlayerPose mirror() {
		PlayerPose pose = new PlayerPose();
		for (PlayerJoint joint : PlayerJoint.ALL) {
			Quaterniond r = get(joint);
			pose.get(joint.opposite()).set(r.x, -r.y, -r.z, r.w);
		}
		pose.hips.set(-hips.x, hips.y, hips.z);
		return pose;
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
