package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.smooth;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * L'arbalète vue par ses yeux : elle pointe toujours devant lui, seule la main qui tend la corde fait un grand geste.
 *
 * @param hold  la poignée, à l'écran
 * @param under la main sous la poignée
 * @param other l'autre main : sur la corde, puis sous le fût
 * @param share de 0 à 1 : sa part, quand un autre geste s'y mêle
 */
record CrossbowView(Hold hold, Vector3d under, Vector3d other, double share) {
	/** Où est la poignée, en blocs : arbalète abaissée, en train de se charger, puis épaulée. */
	private static final Vector3d LOWERED = new Vector3d(0.46, -0.4, -0.78);
	private static final Vector3d LOADING = new Vector3d(0.3, -0.35, -0.9);
	private static final Vector3d AIMED = new Vector3d(0.17, -0.3, -0.93);
	/** De combien elle est tournée vers la gauche, et de combien elle pointe vers le haut, en degrés. */
	private static final double LOADING_YAW = 20;
	private static final double LOWERED_YAW = 4;
	private static final double LOADING_PITCH = 22;
	private static final double AIMED_PITCH = 14;

	/** Depuis la poignée : x à droite, y au-dessus, z vers l'arrière. */
	private static final Vector3d UNDER = new Vector3d(0.02, -0.15, 0);
	private static final Vector3d STRING = new Vector3d(-0.23, -0.03, -0.31);
	private static final Vector3d LATCH = new Vector3d(-0.21, -0.03, -0.06);
	private static final Vector3d FRONT = new Vector3d(-0.1, -0.14, -0.3);
	/** En passant de la corde au fût, sa main contourne l'arbalète. */
	private static final double AROUND = 0.05;

	/** @param time l'instant du geste {@link BowGestures#CROSSBOW} */
	static CrossbowView at(double time, boolean left) {
		double pulled = smooth(time, BowGestures.WIND_TIME, BowGestures.WOUND_TIME);
		double aimed = smooth(time, BowGestures.WOUND_TIME + 0.03, BowGestures.AIM_TIME - 0.05);
		double click = smooth(time, 1.4, 1.5) * (1 - smooth(time, 1.5, 1.75));
		double kick = smooth(time, BowGestures.BOLT_TIME - 0.02, 2.6) * (1 - smooth(time, 2.6, 3));
		double lowered = smooth(time, 3, 3.5);

		Vector3d grip = new Vector3d(LOADING).add(0, -0.02 * pulled, 0.05 * pulled).lerp(AIMED, aimed).lerp(LOWERED, lowered)
			.add(0, 0.015 * kick - 0.02 * click, 0.12 * kick);
		double yaw = LOADING_YAW * (1 - aimed) + LOWERED_YAW * lowered;
		double pitch = LOADING_PITCH + (AIMED_PITCH - LOADING_PITCH) * aimed + 2 * pulled * (1 - aimed) - 3 * click + 7 * kick;
		Quaterniond turn = new Quaterniond().rotateY(Math.toRadians(yaw)).rotateX(Math.toRadians(pitch));

		Vector3d other = new Vector3d(STRING).lerp(LATCH, pulled).lerp(FRONT, aimed).add(-AROUND * Math.sin(Math.PI * aimed), 0, 0);
		Hold hold = new Hold(grip, turn.transform(new Vector3d(0, 0, -1)), turn.transform(new Vector3d(0, 1, 0)));
		CrossbowView view = new CrossbowView(hold, turn.transform(new Vector3d(UNDER)).add(grip), turn.transform(other).add(grip), 1);
		return left ? view.mirror() : view;
	}

	CrossbowView towards(CrossbowView to, double amount) {
		return new CrossbowView(hold.towards(to.hold, amount), under.lerp(to.under, amount, new Vector3d()), other.lerp(to.other, amount, new Vector3d()),
			share + (to.share - share) * amount);
	}

	CrossbowView shared(double amount) {
		return new CrossbowView(hold, under, other, amount);
	}

	private CrossbowView mirror() {
		return new CrossbowView(new Hold(flip(hold.point()), flip(hold.direction()), flip(hold.edge())), flip(under), flip(other), share);
	}

	private static Vector3d flip(Vector3d vector) {
		return new Vector3d(-vector.x, vector.y, vector.z);
	}
}
