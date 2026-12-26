package com.norako.fracturia.client.entity.player;

/** Une suite de poses clés, reliées en douceur. */
final class KeyPoses {
	private final Curve curve;

	/**
	 * Chaque ligne : l'instant en secondes, puis bassin (déplacement x y z, rotation x y z), buste (x y z), tête (x y z),
	 * bras gauche puis droit (avant, écart, coude, torsion), jambe gauche puis droite (avant, écart, genou).
	 */
	KeyPoses(double[]... keys) {
		curve = Curve.of(keys);
	}

	PlayerPose at(double time) {
		double[] v = curve.at(time);
		return new PlayerPose().moveHips(v[0], v[1], v[2])
			.turn(PlayerJoint.HIPS, v[3], v[4], v[5])
			.turn(PlayerJoint.CHEST, v[6], v[7], v[8])
			.turn(PlayerJoint.HEAD, v[9], v[10], v[11])
			.arm(true, v[12], v[13], v[14], v[15])
			.arm(false, v[16], v[17], v[18], v[19])
			.leg(true, v[20], v[21], v[22])
			.leg(false, v[23], v[24], v[25]);
	}
}
