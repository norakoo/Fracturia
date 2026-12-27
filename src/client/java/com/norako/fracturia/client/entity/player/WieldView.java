package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import com.norako.fracturia.client.entity.player.Strikes.Strike;
import java.util.Map;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Les coups à la première personne, avec l'aspect du jeu : l'objet part de la place que le jeu lui donne, bascule comme dans le
 * jeu, et y revient. Seul le mouvement change : il prend son élan, frappe, emporte l'arme, puis la ramène.
 */
final class WieldView {
	/**
	 * Une façon de frapper.
	 *
	 * @param side  vers où l'objet bascule, en degrés : 0 droit devant, 90 à gauche ; le jeu fait 45
	 * @param curve le moment, de combien l'objet s'écarte de sa place (x à droite, y en haut, z vers lui, en blocs), puis de
	 *              combien il bascule (en arrière), penche et tourne, en degrés
	 */
	private record Way(double side, Curve curve) {
	}

	/** De -1 au début de l'élan à 0 à l'impact, puis à 1 de retour à sa place. */
	private static final Map<Gesture, Way[]> STRIKES = Map.of(
		// Taille de droite à gauche ; revers ; estoc ; grand coup par-dessus.
		WeaponGestures.SWORD, new Way[] {
			new Way(45, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.08, 0.12, -0.04, 9, 8, 0), key(0, -0.32, 0.05, -0.2, -56, -14, 0), key(0.16, -0.46, -0.08, -0.2, -88, -22, -8),
				key(0.34, -0.46, -0.22, -0.13, -100, -22, -12), key(0.68, -0.18, -0.17, -0.03, -36, -6, -4), key(0.86, -0.03, -0.03, 0, 3, 1, 0), key(1, 0, 0, 0, 0, 0, 0))),
			new Way(60, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.5, -0.06, -0.14, -84, -10, 0), key(0, -0.32, 0.06, -0.24, -50, -8, 0), key(0.16, -0.12, 0.13, -0.18, -10, 4, 0),
				key(0.34, -0.06, 0.1, -0.08, 6, 8, 0), key(0.68, 0, 0, 0, 3, 2, 0), key(1, 0, 0, 0, 0, 0, 0))),
			new Way(24, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.06, 0.02, 0.12, -30, -4, 0), key(0, -0.32, 0.03, -0.36, -72, -12, 0), key(0.12, -0.33, 0.02, -0.43, -75, -12, 0),
				key(0.34, -0.24, 0.02, -0.16, -58, -8, 0), key(0.7, -0.05, 0, 0, -14, -1, 0), key(1, 0, 0, 0, 0, 0, 0))),
			new Way(12, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.16, 0.24, -0.04, 12, 4, 0), key(0, -0.24, 0.1, -0.25, -54, -4, 0), key(0.15, -0.26, -0.08, -0.26, -90, -6, 0),
				key(0.34, -0.24, -0.22, -0.17, -104, -6, 0), key(0.7, -0.08, -0.18, -0.02, -34, -2, 0), key(0.88, -0.01, -0.03, 0, 3, 0, 0), key(1, 0, 0, 0, 0, 0, 0)))},
		// En biais ; de côté ; par-dessus.
		ToolGestures.PICKAXE, new Way[] {
			new Way(45, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.12, 0.18, -0.05, 10, 6, 0), key(0, -0.28, 0.04, -0.22, -56, -12, 0), key(0.1, -0.29, 0, -0.24, -66, -13, 0),
				key(0.24, -0.26, 0.04, -0.19, -47, -11, 0), key(0.62, -0.07, 0.01, -0.03, -6, -2, 0), key(0.84, -0.01, 0, 0, 2, 0, 0), key(1, 0, 0, 0, 0, 0, 0))),
			new Way(66, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.1, 0.15, -0.05, 8, 8, 0), key(0, -0.32, 0.05, -0.2, -54, -12, 0), key(0.1, -0.34, 0.01, -0.22, -64, -14, 0),
				key(0.24, -0.3, 0.05, -0.17, -46, -11, 0), key(0.62, -0.08, 0.01, -0.03, -6, -2, 0), key(0.84, -0.01, 0, 0, 2, 0, 0), key(1, 0, 0, 0, 0, 0, 0))),
			new Way(20, Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.18, 0.2, -0.05, 12, 2, 0), key(0, -0.22, 0.05, -0.24, -58, -6, 0), key(0.1, -0.23, 0.01, -0.26, -68, -7, 0),
				key(0.24, -0.21, 0.05, -0.21, -49, -5, 0), key(0.62, -0.06, 0.01, -0.03, -7, -1, 0), key(0.84, -0.01, 0, 0, 2, 0, 0), key(1, 0, 0, 0, 0, 0, 0)))});

	private WieldView() {
	}

	/** @return null si ce geste n'a pas de coups ici */
	static @Nullable ItemView strike(Gesture gesture, ViewShape shape, Strike strike, int index, double time, boolean left) {
		Way[] ways = STRIKES.get(gesture);
		if (ways == null) {
			return null;
		}
		Way way = ways[Math.floorMod(index, ways.length)];
		double[] v = way.curve.at(strike.phase(time));
		Quaterniond turn = new Quaterniond().rotateY(Math.toRadians(way.side + v[5])).rotateZ(Math.toRadians(v[4])).rotateX(Math.toRadians(v[3]))
			.rotateY(Math.toRadians(-way.side));
		ItemView view = placed(shape, new Vector3d(v[0], v[1], v[2]), turn);
		return left ? view.mirror() : view;
	}

	/** L'objet à la place du jeu, puis déplacé et tourné autour d'elle ; on ne voit pas de bras, comme dans le jeu. */
	static ItemView placed(ViewShape shape, Vector3d moved, Quaterniond turn) {
		Grip grip = shape.view(false);
		Vector3d point = turn.transform(new Vector3d(grip.point())).add(StrikeView.USUAL).add(moved);
		return new ItemView(new Hold(point, turn.transform(new Vector3d(grip.direction())), turn.transform(new Vector3d(grip.edge()))), null, null, 0);
	}
}
