package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.smooth;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** L'arc et l'arbalète vus par ses yeux : l'arc garde la pose du jeu, l'arbalète pointe toujours devant lui. */
final class ShootingView {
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

	/** L'arc tendu, presque comme dans le jeu : de combien il s'écarte de sa place, et comment il est tourné. */
	private static final Vector3d BOW_MOVED = new Vector3d(-0.38, 0.16, -0.14);
	private static final Quaterniond BOW_TURN = new Quaterniond().rotateX(Math.toRadians(-13.935)).rotateY(Math.toRadians(35.3)).rotateZ(Math.toRadians(-9.785))
		.rotateY(Math.toRadians(-20));
	/** De sa poignée à la main qui tire, le long de l'arc et vers l'arrière : corde au repos, puis tendue. */
	private static final double ALONG = -0.12;
	private static final double RELAXED = 0.26;
	private static final double ALONG_BENT = -0.15;
	private static final double BENT = 0.44;
	private static final Vector3d OUT_OF_SIGHT = new Vector3d(-0.35, -1.05, -0.5);
	private static final double TREMBLE = 0.0022;

	private ShootingView() {
	}

	/** Il lève l'arc, la tension le ramène vers lui, il tremble, puis le tir le fait bondir et vibrer. @param time l'instant du geste {@link BowGestures#BOW} */
	static ItemView bow(double time, boolean left) {
		double drawn = smooth(time, BowGestures.DRAW_TIME - 0.15, BowGestures.DRAWN_TIME);
		double shot = time - BowGestures.SHOT_TIME;
		double strain = shot > 0 ? 0 : TREMBLE * smooth(time, 1.2, BowGestures.DRAWN_TIME);
		double kick = shot <= 0 ? 0 : Math.exp(-shot * 9) * Math.sin(Math.min(shot * 26, 26)) * smooth(shot, 0, 0.04);
		double lowered = smooth(time, BowGestures.SHOT_TIME + 0.16, 2.6);

		Vector3d moved = new Vector3d(BOW_MOVED).add(strain * Math.sin(time * 90) - 0.03 * drawn, strain * Math.sin(time * 110) + 0.01 * drawn, 0.03 * drawn);
		if (shot > 0) {
			// La corde lâchée : l'arc part en avant, puis revient.
			moved.z -= 0.05 * smooth(shot, 0, 0.05);
		}
		moved.add(0, 0.02 * kick, -0.09 * kick);
		Quaterniond turn = new Quaterniond(BOW_TURN).rotateX(Math.toRadians(2.5 * drawn * (shot > 0 ? 1 - smooth(shot, 0, 0.05) : 1) - 7 * kick));
		moved.mul(1 - lowered);
		turn.slerp(new Quaterniond(), lowered);
		ItemView bow = WieldView.placed(ViewShape.BOW, moved, turn, null, false);
		Vector3d string = new Vector3d(bow.hold().point()).fma(ALONG + (ALONG_BENT - ALONG) * drawn, bow.hold().direction())
			.fma(-(RELAXED + (BENT - RELAXED) * drawn), bow.hold().edge());
		string.lerp(OUT_OF_SIGHT, smooth(shot, 0, 0.32));
		ItemView view = new ItemView(bow.hold(), bow.under(), string, bow.low());
		return left ? view.mirror() : view;
	}

	/** @param time l'instant du geste {@link BowGestures#CROSSBOW} */
	static ItemView crossbow(double time, boolean left) {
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
		ItemView view = new ItemView(hold, turn.transform(new Vector3d(UNDER)).add(grip), turn.transform(other).add(grip), 0);
		return left ? view.mirror() : view;
	}
}
