package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.smooth;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** L'arc et l'arbalète vus par ses yeux : ils pointent toujours devant lui, seule la main qui tend la corde fait un grand geste. */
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

	/** L'arc : quand il le lève, corde bandée, puis quand il le baisse. */
	private static final Vector3d BOW_RAISED = new Vector3d(0.28, -0.19, -1.05);
	private static final Vector3d BOW_DRAWN = new Vector3d(0.16, -0.11, -1.1);
	private static final Vector3d BOW_LOWERED = new Vector3d(0.5, -0.32, -0.9);
	/** De combien son haut penche vers l'extérieur, en degrés. */
	private static final double RAISED_CANT = 28;
	private static final double DRAWN_CANT = 12;
	/** Tourné vers la gauche, pour voir la corde se tendre et la flèche. */
	private static final double BOW_YAW = 40;
	private static final double BOW_PITCH = 4;
	/** Ses bras viennent presque des coins de l'écran. */
	private static final double BOW_LOW = 0.4;
	/** Depuis sa poignée : la corde au repos, puis bandée. */
	private static final Vector3d BOWSTRING = new Vector3d(0.05, -0.15, 0.28);
	private static final Vector3d BENT_BOWSTRING = new Vector3d(0.05, -0.19, 0.44);
	/** L'autre main serre un peu sous la flèche, pour ne pas la cacher. */
	private static final Vector3d BOW_HAND = new Vector3d(-0.02, -0.11, 0);
	private static final Vector3d OUT_OF_SIGHT = new Vector3d(0.6, -1.05, -0.5);
	private static final double TREMBLE = 0.0025;

	private ShootingView() {
	}

	/** Comme un vrai archer, il tend la corde de sa main habile, et l'autre porte l'arc. @param time l'instant du geste {@link BowGestures#BOW} */
	static ItemView bow(double time, boolean left) {
		double drawn = smooth(time, BowGestures.DRAW_TIME, BowGestures.DRAWN_TIME);
		double strain = TREMBLE * smooth(time, 1.5, BowGestures.DRAWN_TIME) * (1 - smooth(time, BowGestures.SHOT_TIME - 0.02, BowGestures.SHOT_TIME));
		double kick = smooth(time, BowGestures.SHOT_TIME - 0.01, 2.04) * (1 - smooth(time, 2.04, 2.36));
		double lowered = smooth(time, 2.1, 2.44);

		Vector3d grip = new Vector3d(BOW_RAISED).lerp(BOW_DRAWN, drawn).lerp(BOW_LOWERED, lowered).add(strain * Math.sin(time * 90), strain * Math.sin(time * 110), -0.07 * kick);
		double cant = RAISED_CANT + (DRAWN_CANT - RAISED_CANT) * drawn * (1 - lowered) - 6 * kick;
		Quaterniond turn = new Quaterniond().rotateY(Math.toRadians(BOW_YAW)).rotateX(Math.toRadians(BOW_PITCH - 5 * kick)).rotateZ(Math.toRadians(-cant));

		Vector3d string = turn.transform(new Vector3d(BOWSTRING).lerp(BENT_BOWSTRING, drawn)).add(grip);
		string.lerp(OUT_OF_SIGHT, smooth(time, BowGestures.SHOT_TIME, 2.3));
		Hold hold = new Hold(grip, turn.transform(new Vector3d(0, 1, 0)), turn.transform(new Vector3d(0, 0, -1)));
		ItemView view = new ItemView(hold, string, turn.transform(new Vector3d(BOW_HAND)).add(grip), BOW_LOW);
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
