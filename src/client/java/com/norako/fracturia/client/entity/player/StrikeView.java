package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import com.norako.fracturia.client.entity.player.Strikes.Strike;
import java.util.Map;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Les autres gestes vus par ses yeux, faits exprès pour cette vue : lancer, poser, pêcher, abattre la masse, les poings. Les coups
 * des armes et des outils sont dans {@link WieldView}.
 *
 * <p>Chaque ligne : le moment, puis de combien la main s'écarte de sa garde (x à droite, y en haut, z vers lui, en
 * blocs), puis comment l'objet tourne autour d'elle, en degrés (vers la gauche, vers lui, et penché à gauche).
 */
final class StrikeView {
	/** La place que le jeu donne à un objet. */
	static final Vector3d USUAL = new Vector3d(0.56, -0.52, -0.72);
	/** Avant cet instant du geste de la masse, il frappe ; après, il l'abat en tombant. */
	private static final double SMASHING = 2;
	/** Sur le manche, de sa main à l'autre, en blocs. */
	private static final double BOTH_HANDS = 0.17;
	/** Où le jeu montre sa main vide. */
	private static final Vector3d BARE_HAND = new Vector3d(0.73, -0.48, -1.04);
	private static final Vector3d PULLING_HAND = new Vector3d(-0.24, -0.06, 0.08);

	/** Les coups : -1 au début de l'élan, 0 à l'impact, 1 de retour en garde. */
	private static final Map<Gesture, Curve[]> STRIKES = Map.ofEntries(
		Map.entry(ToolGestures.THROW, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.4, -0.12, 0.26, -0.06, 0, 20, -10), key(0, -0.24, 0.3, -0.4, 10, -40, 10), key(0.16, -0.32, 0.18, -0.46, 14, -56, 16),
				key(0.6, -0.12, 0, -0.12, 5, -14, 4), key(1, 0, 0, 0, 0, 0, 0))}),
		Map.entry(HandGestures.PLACE, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.5, 0, 0.08, 0.06, 0, 6, 0), key(0, -0.16, 0.14, -0.28, 6, -16, 4), key(0.14, -0.17, 0.11, -0.3, 6, -18, 4), key(0.6, -0.04, 0.02, -0.04, 1, -3, 1),
				key(1, 0, 0, 0, 0, 0, 0))}));

	/** Un petit coup vers l'avant, pour tout le reste : cisailles, briquet, pinceau, nourriture... */
	private static final Curve[] POKE = {
		Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.08, 0.14, -0.02, 20, 4, -8), key(0, -0.22, 0.2, -0.32, 34, -36, 8), key(0.12, -0.23, 0.18, -0.34, 35, -40, 9),
			key(0.6, -0.06, 0.04, -0.05, 10, -6, 2), key(1, 0, 0, 0, 0, 0, 0)),
		Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.18, 0.14, -0.04, 28, 4, 10), key(0, -0.2, 0.22, -0.32, 26, -36, -6), key(0.12, -0.2, 0.2, -0.34, 25, -40, -8),
			key(0.6, -0.05, 0.04, -0.05, 8, -6, -1), key(1, 0, 0, 0, 0, 0, 0))};

	/** La canne, à l'instant du geste : il lance, tient la ligne, puis ferre. */
	private static final Curve ROD = Curve.of(key(0.2, 0, 0, 0, 0, 0, 0), key(0.44, -0.08, 0.15, 0.105, 30, 10, -8), key(0.62, -0.12, 0.13, -0.015, 26, -50, 4), key(0.74, -0.12, 0.05, -0.055, 26, -60, 5),
		key(1.2, -0.04, -0.01, 0.145, 16, -28, 2), key(2.2, -0.04, 0, 0.145, 16, -26, 2), key(2.6, -0.04, -0.01, 0.145, 16, -28, 2), key(2.76, -0.06, -0.05, 0.105, 16, -36, 2),
		key(3, -0.08, 0.17, 0.165, 26, 6, -4), key(3.3, -0.02, 0.08, 0.205, 18, 2, -2), key(4.1, 0, 0, 0, 0, 0, 0));
	/** La masse levée à deux mains pendant qu'il tombe, puis abattue. */
	private static final Curve SMASH = Curve.of(key(2, 0, 0, 0, 0, 0, 0), key(2.36, -0.14, 0.134, -0.026, 44, 4, -4), key(2.62, -0.14, 0.174, -0.006, 44, 10, -4), key(2.8, -0.16, 0.094, -0.166, 46, -42, 0),
		key(WeaponGestures.SMASH_TIME, -0.16, -0.086, -0.226, 48, -78, 4), key(2.96, -0.16, -0.136, -0.226, 48, -86, 4), key(3.3, -0.16, -0.116, -0.206, 48, -82, 4), key(3.6, -0.02, -0.206, 0.054, 28, -34, 2),
		key(3.98, 0, 0, 0, 0, 0, 0));
	/** Le trident fait un tour dans sa main, puis il l'arme derrière lui et le lance. */
	private static final Curve THROW = Curve.of(key(0.1, 0, 0, 0, 0, 0, 0), key(0.36, -0.008, 0.142, 0.044, 0, -60, 0), key(0.72, -0.048, 0.262, 0.024, 4, -300, 0), key(0.96, -0.088, 0.382, 0.044, 8, -424, 0),
		key(1.1, -0.098, 0.392, 0.104, 8, -426, 0), key(1.24, -0.098, 0.392, 0.114, 8, -426, 0), key(WeaponGestures.THROW_TIME, -0.148, 0.322, -0.276, 8, -430, 0), key(1.5, -0.228, 0.102, -0.276, 8, -440, 0),
		key(1.8, -0.028, -0.358, 0.184, 0, -420, 0));
	/** Il tire de toutes ses forces pour le rappeler, puis l'attrape. */
	private static final Curve RECALL = Curve.of(key(WeaponGestures.RECALL_TIME, 0.072, -0.258, 0.284, 0, -20, 0), key(2.5, -0.128, 0.262, -0.176, 0, -30, 4), key(2.62, -0.128, 0.262, -0.136, 0, -30, 4),
		key(2.82, -0.108, 0.252, -0.096, 0, -28, 4), key(2.94, -0.088, 0.262, -0.016, 0, -24, 6), key(3.06, 0.012, 0.142, 0.224, 0, -4, 8), key(3.3, 0.132, -0.118, 0.264, 0, -10, 6), key(3.86, 0, 0, 0, 0, 0, 0));

	/** Un poing qui casse un bloc, x, y, z à l'écran : il part, touche, revient en garde et s'arme pendant que l'autre frappe. */
	private static final Curve JAB = Curve.of(key(0, 0.35, -0.32, -0.7), key(0.125, 0.1, -0.12, -1.22), key(0.19, 0.11, -0.14, -1.18), key(0.42, 0.31, -0.32, -0.86), key(0.7, 0.35, -0.38, -0.72),
		key(1, 0.35, -0.32, -0.7));

	/** Un petit objet plat reste tourné vers lui, au lieu de se montrer par la tranche. */
	private static final double FLAT_TURN = 0.3;

	private StrikeView() {
	}

	/** Il casse un bloc à mains nues. @param both vrai si ses deux poings frappent tour à tour */
	static ItemView fists(double time, boolean both, boolean left) {
		double period = both ? 2 * HandGestures.JAB_TIME : HandGestures.JAB_TIME;
		double turn = Math.clamp(time / period, 0, 1);
		Vector3d fist = new Vector3d(JAB.at(turn));
		Vector3d second = both ? new Vector3d(JAB.at((turn + 0.5) % 1)).mul(-1, 1, 1) : null;
		ItemView view = new ItemView(new Hold(new Vector3d(fist), new Vector3d(0, 1, 0), new Vector3d(0, 0, -1)), fist, second, 0);
		return left ? view.mirror() : view;
	}

	/**
	 * @param shape  l'objet tenu, ou null si sa main est vide
	 * @param strike le coup en cours, ou null si le geste dure
	 * @param index  lequel des coups de ce geste
	 * @param time   l'instant du geste
	 * @return null si le geste se fait à mains nues
	 */
	static @Nullable ItemView at(Gesture gesture, @Nullable ViewShape shape, @Nullable Strike strike, int index, double time, boolean left) {
		boolean thrown = gesture == WeaponGestures.TRIDENT_THROW;
		boolean smash = gesture == WeaponGestures.MACE && time >= SMASHING;
		boolean recalled = thrown && time >= WeaponGestures.RECALL_TIME;
		double[] v;
		// Il a tout lancé : sa main vide revient directement à sa place.
		double bare = recalled ? 1 - Curve.smooth(time, WeaponGestures.RECALL_TIME, 2.5) : Curve.smooth(time, 1.42, 1.72);
		if (thrown) {
			v = (recalled ? RECALL : THROW).at(time);
		} else if (smash) {
			v = SMASH.at(time);
		} else if (gesture == ToolGestures.ROD) {
			v = ROD.at(time);
		} else if (strike == null || shape == null && !STRIKES.containsKey(gesture)) {
			return null;
		} else {
			Curve[] ways = STRIKES.getOrDefault(gesture, POKE);
			double phase = strike.phase(time);
			bare = Curve.smooth(phase, 0.25, 0.9);
			v = ways[Math.floorMod(index, ways.length)].at(phase);
		}
		ItemView guard = WieldView.rest(shape == null ? thrown ? ViewShape.TRIDENT : ViewShape.FLAT : shape, false);
		Hold rest = guard.hold();
		Quaterniond turn = new Quaterniond().rotateY(Math.toRadians(v[3])).rotateX(Math.toRadians(v[4])).rotateZ(Math.toRadians(v[5]));
		Vector3d hand = new Vector3d(rest.point()).add(v[0], v[1], v[2]);
		if (shape == null) {
			hand.lerp(BARE_HAND, bare);
		}
		if (recalled) {
			double effort = 0.004 * (1 - Curve.smooth(time, 2.82, WeaponGestures.RECALL_END)) * Curve.smooth(time, 2.3, 2.6);
			hand.add(effort * Math.sin(time * 95), effort * Math.sin(time * 120), 0);
		}
		Vector3d direction = turn.transform(new Vector3d(rest.direction()));
		Vector3d other = smash ? new Vector3d(direction).mul(BOTH_HANDS).add(hand) : recalled ? new Vector3d(PULLING_HAND).add(hand) : null;
		Hold hold = new Hold(hand, direction, turn.transform(new Vector3d(rest.edge())));
		if (shape == ViewShape.FLAT) {
			Hold turned = rest.towards(hold, FLAT_TURN);
			hold = new Hold(hand, turned.direction(), turned.edge());
		}
		ItemView view = new ItemView(hold, new Vector3d(guard.under()).sub(rest.point()).add(hand), other, ItemView.FROM_SHOULDER);
		return left ? view.mirror() : view;
	}
}
