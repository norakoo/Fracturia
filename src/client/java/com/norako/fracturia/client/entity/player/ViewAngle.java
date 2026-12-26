package com.norako.fracturia.client.entity.player;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Comment un geste se présente à la première personne, pour qu'on le voie bien sans qu'il cache le viseur.
 *
 * @param move décalage à l'écran, en blocs, pour un droitier
 * @param dip  à quel point ce qui est proche de lui descend, en degrés
 * @param cant à quel point le haut penche vers l'extérieur, en degrés
 */
record ViewAngle(Vector3d move, double dip, double cant) {
	static final ViewAngle PLAIN = new ViewAngle(new Vector3d(), 0, 0);
	private static final ViewAngle BOW = new ViewAngle(new Vector3d(0.16, -0.14, 0), 25, 34);
	private static final ViewAngle WINDING = new ViewAngle(new Vector3d(-0.05, 0.2, -0.1), 0, 0);
	private static final ViewAngle AIMING = new ViewAngle(new Vector3d(-0.02, -0.12, -0.12), 14, 0);
	private static final ViewAngle THROWING = new ViewAngle(new Vector3d(0.16, -0.34, -0.3), 0, 0);

	private static final ViewAngle SMASHING = new ViewAngle(new Vector3d(0.24, -0.12, -0.45), 0, 0);

	/** Autour d'une main tendue devant lui. */
	private static final Vector3d PIVOT = new Vector3d(0, -0.2, -1.1);

	static ViewAngle of(Gesture gesture, double time) {
		if (gesture == BowGestures.BOW) {
			return BOW;
		}
		if (gesture == BowGestures.CROSSBOW) {
			return WINDING.towards(AIMING, Curve.smooth(time, BowGestures.WOUND_TIME, BowGestures.AIM_TIME - 0.2));
		}
		if (gesture == WeaponGestures.MACE) {
			return PLAIN.towards(SMASHING, Curve.smooth(time, 1.9, 2.2) * (1 - Curve.smooth(time, WeaponGestures.SMASH_TIME, 3.7)));
		}
		return gesture == WeaponGestures.TRIDENT_THROW ? THROWING : PLAIN;
	}

	ViewAngle towards(ViewAngle to, double amount) {
		return new ViewAngle(move.lerp(to.move, amount, new Vector3d()), dip + (to.dip - dip) * amount, cant + (to.cant - cant) * amount);
	}

	private Quaterniond turn(double side) {
		return new Quaterniond().rotateX(Math.toRadians(dip)).rotateZ(Math.toRadians(-side * cant));
	}

	/** @param side 1 pour un droitier, -1 pour un gaucher */
	Vector3d place(Vector3d point, double side) {
		return turn(side).transform(point.sub(PIVOT)).add(PIVOT).add(side * move.x, move.y, move.z);
	}

	Vector3d direction(Vector3d direction, double side) {
		return turn(side).transform(direction);
	}
}
