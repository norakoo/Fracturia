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
 * Les coups et les lancers vus par ses yeux, faits exprès pour cette vue : il prend son élan, frappe net au milieu de l'écran,
 * puis l'objet revient en souplesse.
 *
 * <p>Chaque ligne : le moment, puis de combien la main s'écarte de sa place habituelle (x à droite, y en haut, z vers lui, en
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
		// Par-dessus l'épaule ; en biais depuis la droite ; en biais depuis la gauche.
		Map.entry(ToolGestures.PICKAXE, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.22, 0.22, -0.12, 40, 16, -2), key(0, -0.2, 0.16, -0.3, 48, -50, 4), key(0.1, -0.21, 0.12, -0.32, 50, -58, 5),
				key(0.24, -0.2, 0.16, -0.27, 48, -46, 4), key(0.62, -0.07, 0.05, -0.05, 16, -6, 0), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.2, 0.2, -0.12, 40, 8, -20), key(0, -0.24, 0.14, -0.3, 50, -48, 20), key(0.1, -0.26, 0.1, -0.32, 53, -56, 24),
				key(0.24, -0.24, 0.14, -0.27, 50, -44, 18), key(0.62, -0.08, 0.04, -0.05, 16, -6, 2), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.28, 0.24, -0.1, 46, 16, 14), key(0, -0.16, 0.18, -0.3, 40, -52, -10), key(0.1, -0.15, 0.14, -0.32, 40, -60, -13),
				key(0.24, -0.15, 0.18, -0.27, 40, -48, -9), key(0.62, -0.05, 0.05, -0.05, 14, -6, -2), key(1, 0, 0, 0, 0, 0, 0))}),
		// De côté, en travers ; par-dessus ; en revers.
		Map.entry(ToolGestures.AXE, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.18, 0.18, -0.12, 40, 6, -30), key(0, -0.26, 0.16, -0.28, 50, -42, 34), key(0.1, -0.3, 0.13, -0.3, 56, -48, 42),
				key(0.26, -0.26, 0.16, -0.25, 50, -38, 32), key(0.64, -0.08, 0.04, -0.05, 16, -6, 4), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.24, 0.23, -0.12, 42, 18, -4), key(0, -0.2, 0.17, -0.3, 46, -52, 6), key(0.1, -0.21, 0.13, -0.32, 48, -60, 8),
				key(0.26, -0.2, 0.17, -0.26, 46, -46, 6), key(0.64, -0.07, 0.05, -0.05, 15, -6, 1), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.4, 0.18, -0.1, 60, -10, 34), key(0, -0.2, 0.2, -0.28, 34, -44, -18), key(0.1, -0.15, 0.18, -0.28, 30, -46, -28),
				key(0.26, -0.15, 0.18, -0.23, 30, -38, -22), key(0.64, -0.04, 0.05, -0.05, 10, -6, -4), key(1, 0, 0, 0, 0, 0, 0))}),
		// Il plante la pelle, la soulève chargée, puis la vide de côté.
		Map.entry(ToolGestures.SHOVEL, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.12, 0.2, 0.02, 24, -34, 0), key(0, -0.24, 0.2, -0.34, 30, -84, 0), key(0.08, -0.24, 0.16, -0.38, 30, -88, 0),
				key(0.3, -0.2, 0.26, -0.24, 28, -44, -4), key(0.5, -0.1, 0.24, -0.16, 14, -30, -34), key(0.78, -0.02, 0.06, -0.03, 4, -6, -8), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.08, 0.22, 0.02, 20, -32, -8), key(0, -0.22, 0.21, -0.34, 34, -82, 8), key(0.08, -0.22, 0.17, -0.38, 34, -86, 8),
				key(0.3, -0.22, 0.26, -0.24, 34, -42, 8), key(0.5, -0.34, 0.24, -0.16, 46, -28, 36), key(0.78, -0.08, 0.05, -0.03, 12, -6, 8), key(1, 0, 0, 0, 0, 0, 0))}),
		// Il frappe la terre, puis tire vers lui.
		Map.entry(ToolGestures.HOE, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.22, 0.24, -0.12, 42, 14, 0), key(0, -0.2, 0.16, -0.38, 46, -58, 4), key(0.08, -0.2, 0.13, -0.38, 46, -64, 4),
				key(0.4, -0.16, 0.08, -0.08, 40, -48, 2), key(0.66, -0.08, 0.07, 0, 20, -14, 0), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.19, 0.22, -0.12, 40, 8, -14), key(0, -0.22, 0.16, -0.38, 50, -56, 16), key(0.08, -0.22, 0.13, -0.38, 50, -62, 16),
				key(0.4, -0.12, 0.08, -0.08, 38, -46, 8), key(0.66, -0.05, 0.07, 0, 18, -14, 2), key(1, 0, 0, 0, 0, 0, 0))}),
		// Descente de droite à gauche ; revers ; estoc ; grand coup par-dessus.
		Map.entry(WeaponGestures.SWORD, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.45, -0.2, 0.24, -0.16, 38, -4, -34), key(0, -0.28, 0.22, -0.3, 38, -38, 36), key(0.2, -0.48, 0.2, -0.3, 50, -50, 66),
				key(0.36, -0.56, 0.14, -0.26, 52, -52, 76), key(0.68, -0.24, -0.02, -0.1, 24, -22, 32), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.4, -0.5, 0.22, -0.26, 50, -48, 62), key(0, -0.3, 0.24, -0.32, 34, -46, 14), key(0.2, -0.06, 0.2, -0.28, 16, -40, -40),
				key(0.36, 0, 0.14, -0.18, 10, -34, -50), key(0.68, 0, 0.02, -0.05, 4, -10, -14), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.4, -0.14, 0.18, 0.08, 26, -46, 10), key(0, -0.32, 0.24, -0.52, 22, -78, 20), key(0.12, -0.33, 0.24, -0.6, 22, -80, 22),
				key(0.34, -0.26, 0.2, -0.26, 22, -64, 16), key(0.7, -0.07, 0.05, -0.02, 8, -16, 4), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.4, -0.3, 0.32, -0.14, 42, 18, 8), key(0, -0.24, 0.22, -0.36, 40, -56, 6), key(0.16, -0.26, 0.08, -0.36, 42, -80, 8),
				key(0.34, -0.25, 0.04, -0.26, 40, -74, 7), key(0.7, -0.1, -0.03, -0.06, 15, -22, 2), key(1, 0, 0, 0, 0, 0, 0))}),
		// Lourde : l'élan est long, elle emporte son bras.
		Map.entry(WeaponGestures.MACE, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.36, -0.24, 0.18, -0.16, 36, -2, -26), key(0, -0.26, 0.14, -0.3, 40, -40, 30), key(0.2, -0.42, 0.1, -0.32, 48, -56, 54),
				key(0.4, -0.48, 0.05, -0.27, 50, -56, 60), key(0.74, -0.18, -0.05, -0.08, 18, -18, 20), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.36, -0.44, 0.16, -0.24, 48, -42, 50), key(0, -0.26, 0.18, -0.3, 36, -46, 8), key(0.2, -0.08, 0.12, -0.28, 18, -42, -30),
				key(0.4, -0.04, 0.06, -0.18, 14, -34, -36), key(0.74, 0, -0.03, -0.05, 4, -9, -10), key(1, 0, 0, 0, 0, 0, 0))}),
		// Deux estocs, puis un balayage.
		Map.entry(WeaponGestures.SPEAR, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.2, 0.26, 0.06, 14, -44, 0), key(0, -0.36, 0.34, -0.5, 16, -66, 0), key(0.12, -0.37, 0.34, -0.58, 16, -68, 0),
				key(0.4, -0.28, 0.28, -0.14, 14, -52, 0), key(0.72, -0.08, 0.08, -0.01, 5, -14, 0), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.16, 0.38, 0.06, 14, -56, 0), key(0, -0.34, 0.42, -0.5, 16, -74, 0), key(0.12, -0.36, 0.4, -0.58, 16, -76, 0),
				key(0.4, -0.26, 0.34, -0.14, 14, -58, 0), key(0.72, -0.08, 0.1, -0.01, 5, -16, 0), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.16, 0.28, -0.08, 6, -34, -18), key(0, -0.3, 0.3, -0.28, 16, -56, 12), key(0.18, -0.42, 0.26, -0.24, 40, -56, 28),
				key(0.4, -0.4, 0.18, -0.14, 42, -46, 30), key(0.72, -0.12, 0.03, -0.03, 13, -13, 8), key(1, 0, 0, 0, 0, 0, 0))}),
		Map.entry(WeaponGestures.TRIDENT, new Curve[] {
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.3, 0.3, 0.02, 14, -36, 0), key(0, -0.46, 0.4, -0.54, 16, -56, 0), key(0.12, -0.47, 0.4, -0.62, 16, -58, 0),
				key(0.4, -0.36, 0.32, -0.18, 14, -44, 0), key(0.72, -0.1, 0.08, -0.02, 5, -11, 0), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.16, 0.34, -0.02, -8, -22, -26), key(0, -0.4, 0.38, -0.34, 18, -46, 14), key(0.18, -0.52, 0.3, -0.28, 40, -48, 36),
				key(0.4, -0.48, 0.2, -0.16, 42, -40, 38), key(0.72, -0.15, 0.02, -0.03, 13, -12, 11), key(1, 0, 0, 0, 0, 0, 0)),
			Curve.of(key(-1, 0, 0, 0, 0, 0, 0), key(-0.42, -0.22, 0.46, 0.02, 12, -46, 0), key(0, -0.44, 0.48, -0.52, 16, -64, 0), key(0.12, -0.46, 0.45, -0.6, 16, -66, 0),
				key(0.4, -0.34, 0.38, -0.18, 14, -50, 0), key(0.72, -0.1, 0.1, -0.02, 5, -13, 0), key(1, 0, 0, 0, 0, 0, 0))}),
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
	private static final Curve ROD = Curve.of(key(0.2, 0, 0, 0, 0, 0, 0), key(0.44, -0.16, 0.24, -0.16, 30, 10, -8), key(0.62, -0.2, 0.22, -0.28, 26, -50, 4), key(0.74, -0.2, 0.14, -0.32, 26, -60, 5),
		key(1.2, -0.12, 0.08, -0.12, 16, -28, 2), key(2.2, -0.12, 0.09, -0.12, 16, -26, 2), key(2.6, -0.12, 0.08, -0.12, 16, -28, 2), key(2.76, -0.14, 0.04, -0.16, 16, -36, 2),
		key(3, -0.16, 0.26, -0.1, 26, 6, -4), key(3.3, -0.1, 0.17, -0.06, 18, 2, -2), key(4.1, 0, 0, 0, 0, 0, 0));
	/** La masse levée à deux mains pendant qu'il tombe, puis abattue. */
	private static final Curve SMASH = Curve.of(key(2, 0, 0, 0, 0, 0, 0), key(2.36, -0.3, 0.3, -0.24, 44, 4, -4), key(2.62, -0.3, 0.34, -0.22, 44, 10, -4), key(2.8, -0.32, 0.26, -0.38, 46, -42, 0),
		key(WeaponGestures.SMASH_TIME, -0.32, 0.08, -0.44, 48, -78, 4), key(2.96, -0.32, 0.03, -0.44, 48, -86, 4), key(3.3, -0.32, 0.05, -0.42, 48, -82, 4), key(3.6, -0.18, -0.04, -0.16, 28, -34, 2),
		key(3.98, 0, 0, 0, 0, 0, 0));
	/** Le trident fait un tour dans sa main, puis il l'arme derrière lui et le lance. */
	private static final Curve THROW = Curve.of(key(0.1, 0, 0, 0, 0, 0, 0), key(0.36, -0.38, 0.5, -0.24, 0, -60, 0), key(0.72, -0.42, 0.62, -0.26, 4, -300, 0), key(0.96, -0.46, 0.74, -0.24, 8, -424, 0),
		key(1.1, -0.47, 0.75, -0.18, 8, -426, 0), key(1.24, -0.47, 0.75, -0.17, 8, -426, 0), key(WeaponGestures.THROW_TIME, -0.52, 0.68, -0.56, 8, -430, 0), key(1.5, -0.6, 0.46, -0.56, 8, -440, 0),
		key(1.8, -0.4, 0, -0.1, 0, -420, 0));
	/** Il tire de toutes ses forces pour le rappeler, puis l'attrape. */
	private static final Curve RECALL = Curve.of(key(WeaponGestures.RECALL_TIME, -0.3, 0.1, 0, 0, -20, 0), key(2.5, -0.5, 0.62, -0.46, 0, -30, 4), key(2.62, -0.5, 0.62, -0.42, 0, -30, 4),
		key(2.82, -0.48, 0.61, -0.38, 0, -28, 4), key(2.94, -0.46, 0.62, -0.3, 0, -24, 6), key(3.06, -0.36, 0.5, -0.06, 0, -4, 8), key(3.3, -0.24, 0.24, -0.02, 0, -10, 6), key(3.86, 0, 0, 0, 0, 0, 0));

	/** Un poing qui casse un bloc, x, y, z à l'écran : il part, touche, revient en garde et s'arme pendant que l'autre frappe. */
	private static final Curve JAB = Curve.of(key(0, 0.35, -0.32, -0.7), key(0.125, 0.1, -0.12, -1.22), key(0.19, 0.11, -0.14, -1.18), key(0.42, 0.31, -0.32, -0.86), key(0.7, 0.35, -0.38, -0.72),
		key(1, 0.35, -0.32, -0.7));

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
			double phase = time < strike.impact() ? (time - strike.impact()) / (strike.impact() - strike.start()) : (time - strike.impact()) / (strike.end() - strike.impact());
			bare = Curve.smooth(phase, 0.25, 0.9);
			v = ways[Math.floorMod(index, ways.length)].at(phase);
		}
		Grip rest = (shape == null ? thrown ? ViewShape.TRIDENT : ViewShape.FLAT : shape).view(false);
		Quaterniond turn = new Quaterniond().rotateY(Math.toRadians(v[3])).rotateX(Math.toRadians(v[4])).rotateZ(Math.toRadians(v[5]));
		Vector3d hand = new Vector3d(USUAL).add(rest.point()).add(v[0], v[1], v[2]);
		if (shape == null) {
			hand.lerp(BARE_HAND, bare);
		}
		if (recalled) {
			double effort = 0.004 * (1 - Curve.smooth(time, 2.82, WeaponGestures.RECALL_END)) * Curve.smooth(time, 2.3, 2.6);
			hand.add(effort * Math.sin(time * 95), effort * Math.sin(time * 120), 0);
		}
		Vector3d direction = turn.transform(new Vector3d(rest.direction()));
		Vector3d other = smash ? new Vector3d(direction).mul(BOTH_HANDS).add(hand) : recalled ? new Vector3d(PULLING_HAND).add(hand) : null;
		ItemView view = new ItemView(new Hold(hand, direction, turn.transform(new Vector3d(rest.edge()))), new Vector3d(hand), other, 1);
		return left ? view.mirror() : view;
	}
}
