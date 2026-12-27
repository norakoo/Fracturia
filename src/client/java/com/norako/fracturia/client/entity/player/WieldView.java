package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import com.norako.fracturia.client.entity.player.Strikes.Strike;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * L'arme maniée par son bras, à la première personne : la main fait de grands gestes en profondeur, l'arme pivote autour du
 * poignet, et le bras suit depuis l'épaule.
 *
 * <p>Chaque ligne : le moment, où est la main (x à droite, y en haut, z vers lui, en blocs, depuis ses yeux), où pointe l'arme
 * (vers la gauche puis vers le haut, en degrés), et vers où regarde son tranchant.
 */
final class WieldView {
	/** Presque la place du jeu : l'objet bien droit à droite de l'écran, un peu avancé pour voir la main qui le tient. */
	private static final double[] REST = {0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8};
	/** Sa main serre l'arc un peu sous la flèche. */
	private static final double UNDER_ARROW = 0.12;
	private static final Vector3d BOW_REST = new Vector3d(-0.14, 0.08, -0.14);

	/** Les coups : -1 au début de l'élan, 0 à l'impact, 1 de retour en garde. */
	private static final Map<Gesture, Curve[]> STRIKES = Map.of(
		// Taille de droite à gauche ; revers ; estoc ; grand coup par-dessus.
		WeaponGestures.SWORD, new Curve[] {
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.45, 0.56, -0.2, -0.62, -20, 96, -0.6, -0.1, -0.8), key(-0.2, 0.42, -0.14, -0.8, -14, 66, -0.8, -0.4, -0.3),
				key(0, 0.12, -0.24, -1.05, 34, 26, -0.8, -0.6, 0), key(0.14, -0.12, -0.36, -0.98, 70, 6, -0.6, -0.8, 0.1), key(0.32, -0.26, -0.42, -0.86, 90, 4, -0.4, -0.9, 0.3),
				key(0.62, 0.3, -0.62, -0.76, 48, 58, -0.5, -0.4, -0.7), key(0.84, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8)),
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.42, -0.14, -0.38, -0.72, 84, 24, 0.4, 0.9, 0.2), key(-0.18, -0.04, -0.32, -0.92, 62, 22, 0.9, 0.6, -0.2),
				key(0, 0.16, -0.24, -1.05, 20, 34, 0.9, 0.35, 0.1), key(0.14, 0.4, -0.16, -0.96, -26, 52, 0.8, 0.5, 0.3), key(0.32, 0.56, -0.2, -0.74, -45, 82, 0.5, 0.3, 0.4),
				key(0.66, 0.56, -0.4, -0.78, 6, 106, -0.4, 0.2, -0.7), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8)),
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.42, 0.52, -0.4, -0.6, 12, 34, -0.4, -0.8, -0.4), key(-0.15, 0.4, -0.34, -0.88, 16, 26, -0.5, -0.8, 0),
				key(0, 0.2, -0.33, -1.14, 18, 24, -0.6, -0.8, 0), key(0.12, 0.18, -0.32, -1.2, 18, 25, -0.6, -0.8, 0), key(0.34, 0.34, -0.38, -0.92, 20, 42, -0.6, -0.6, -0.4),
				key(0.7, 0.5, -0.46, -0.84, 23, 96, -0.6, 0.1, -0.8), key(0.86, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8)),
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.42, 0.44, -0.1, -0.64, 14, 120, -0.5, 0.3, -0.7), key(-0.15, 0.36, -0.08, -0.86, 16, 80, -0.6, -0.2, -0.7),
				key(0, 0.2, -0.26, -1.1, 22, 30, -0.6, -0.8, -0.1), key(0.14, 0.14, -0.36, -1.06, 28, 14, -0.6, -0.8, 0.1), key(0.32, 0.16, -0.42, -0.94, 30, 10, -0.6, -0.8, 0.1),
				key(0.66, 0.4, -0.5, -0.82, 26, 66, -0.6, -0.4, -0.7), key(0.86, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8))},
		// Par-dessus l'épaule ; en biais.
		ToolGestures.PICKAXE, new Curve[] {
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.45, 0.46, -0.16, -0.68, 14, 122, -0.6, 0.4, -0.6), key(-0.2, 0.4, -0.12, -0.86, 14, 88, -0.6, 0, -0.7),
				key(0, 0.2, -0.27, -1.18, 28, 38, -0.75, -0.65, 0), key(0.1, 0.18, -0.31, -1.2, 30, 28, -0.75, -0.65, 0), key(0.24, 0.21, -0.27, -1.12, 28, 40, -0.75, -0.6, -0.1),
				key(0.6, 0.44, -0.4, -0.88, 24, 88, -0.65, 0, -0.75), key(0.82, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8)),
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.45, 0.52, -0.2, -0.68, -10, 112, -0.7, 0.3, -0.5), key(-0.2, 0.44, -0.16, -0.86, -2, 76, -0.8, -0.1, -0.5),
				key(0, 0.16, -0.27, -1.18, 34, 38, -0.9, -0.45, 0), key(0.1, 0.13, -0.3, -1.2, 38, 28, -0.9, -0.45, 0), key(0.24, 0.17, -0.27, -1.12, 35, 40, -0.9, -0.4, -0.1),
				key(0.6, 0.43, -0.4, -0.88, 25, 88, -0.65, 0, -0.75), key(0.82, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8))},
		// De côté ; par-dessus l'épaule.
		ToolGestures.AXE, new Curve[] {
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.45, 0.5, -0.28, -0.6, -62, 48, -0.6, 0.4, -0.7), key(-0.2, 0.42, -0.26, -0.82, -30, 44, -0.9, 0, -0.4),
				key(0, 0.1, -0.3, -1.18, 38, 36, -1, -0.2, 0.1), key(0.1, 0.05, -0.32, -1.2, 46, 33, -1, -0.2, 0.2), key(0.26, 0.1, -0.3, -1.12, 40, 40, -1, -0.15, 0),
				key(0.62, 0.42, -0.42, -0.88, 26, 90, -0.7, 0.1, -0.7), key(0.84, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8)),
			Curve.of(key(-1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8), key(-0.45, 0.46, -0.14, -0.68, 14, 120, -0.6, 0.4, -0.6), key(-0.2, 0.4, -0.1, -0.86, 14, 86, -0.6, 0, -0.7),
				key(0, 0.18, -0.28, -1.18, 30, 36, -0.75, -0.65, 0), key(0.1, 0.16, -0.33, -1.2, 33, 24, -0.75, -0.65, 0), key(0.26, 0.2, -0.28, -1.12, 30, 38, -0.75, -0.6, -0.1),
				key(0.62, 0.44, -0.4, -0.88, 24, 88, -0.65, 0, -0.75), key(0.84, 0.52, -0.45, -0.81, 22, 111, -0.6, 0.2, -0.8), key(1, 0.5, -0.48, -0.86, 24, 102, -0.6, 0.2, -0.8))});

	private WieldView() {
	}

	/** Comment il tient cet objet quand il ne fait rien ; null si le jeu le montre à sa façon. */
	static @Nullable ItemView rest(ItemStack item, boolean left) {
		if (item.getItem() instanceof BowItem) {
			return placed(ViewShape.BOW, BOW_REST, new Quaterniond(), null, left);
		}
		return item.is(ItemTags.SWORDS) || item.is(ItemTags.PICKAXES) || item.is(ItemTags.AXES) ? view(REST, left) : null;
	}

	/** L'objet à la place du jeu, puis déplacé et tourné autour d'elle, sa main dessus. @param other son autre main, à l'écran */
	static ItemView placed(ViewShape shape, Vector3d moved, Quaterniond turn, @Nullable Vector3d other, boolean left) {
		Grip grip = shape.view(false);
		Vector3d point = turn.transform(new Vector3d(grip.point())).add(StrikeView.USUAL).add(moved);
		Vector3d direction = turn.transform(new Vector3d(grip.direction()));
		Vector3d hand = new Vector3d(point).fma(-UNDER_ARROW, direction);
		ItemView view = new ItemView(new Hold(point, direction, turn.transform(new Vector3d(grip.edge()))), hand, other, ItemView.FROM_SHOULDER);
		return left ? view.mirror() : view;
	}

	/** @return null si ce geste n'a pas encore ses propres coups ici */
	static @Nullable ItemView strike(Gesture gesture, Strike strike, int index, double time, boolean left) {
		Curve[] ways = STRIKES.get(gesture);
		return ways == null ? null : view(ways[Math.floorMod(index, ways.length)].at(strike.phase(time)), left);
	}

	private static ItemView view(double[] pose, boolean left) {
		double yaw = Math.toRadians(pose[3]);
		double pitch = Math.toRadians(pose[4]);
		Vector3d hand = new Vector3d(pose[0], pose[1], pose[2]);
		Vector3d direction = new Vector3d(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
		Vector3d edge = new Vector3d(pose[5], pose[6], pose[7]);
		edge.fma(-edge.dot(direction), direction).normalize();
		ItemView view = new ItemView(new Hold(hand, direction, edge), new Vector3d(hand), null, ItemView.FROM_SHOULDER);
		return left ? view.mirror() : view;
	}
}
