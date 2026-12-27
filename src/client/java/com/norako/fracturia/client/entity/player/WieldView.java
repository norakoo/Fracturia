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
	private static final double[] REST = {0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92};
	/** Sa main serre l'arc un peu sous la flèche. */
	private static final double UNDER_ARROW = 0.12;
	private static final Vector3d BOW_REST = new Vector3d(-0.14, 0.08, -0.14);

	/** Les coups : -1 au début de l'élan, 0 à l'impact, 1 de retour en garde. */
	private static final Map<Gesture, Curve[]> STRIKES = Map.of(
		// Taille de droite à gauche ; revers ; estoc ; grand coup par-dessus.
		WeaponGestures.SWORD, new Curve[] {
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.45, 0.55, -0.24, -0.62, -26, 112, -0.35, 0.2, -0.9), key(-0.2, 0.46, -0.2, -0.8, -24, 58, -0.8, -0.5, -0.35),
				key(0, 0.16, -0.27, -1.08, 22, 14, -0.88, -0.42, 0.3), key(0.14, -0.1, -0.4, -0.98, 62, 2, -0.47, -0.4, 0.8), key(0.3, -0.24, -0.62, -0.84, 84, 0, -0.5, -0.5, 0.75),
				key(0.42, 0, -0.86, -0.8, 60, 30, -1, -0.3, 0), key(0.64, 0.38, -0.64, -0.8, 16, 84, -0.4, 0, -0.9), key(0.84, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92),
				key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92)),
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.44, -0.18, -0.42, -0.72, 82, 18, 0.15, 0.4, -0.9), key(-0.2, -0.06, -0.34, -0.92, 58, 12, 0.55, 0.3, -0.8),
				key(0, 0.16, -0.3, -1.08, 12, 14, 0.93, 0.3, -0.1), key(0.14, 0.4, -0.27, -0.98, -22, 30, 0.9, 0.35, 0.15), key(0.32, 0.58, -0.32, -0.78, -30, 64, 0.75, 0.4, -0.5),
				key(0.62, 0.5, -0.44, -0.82, -8, 102, -0.05, 0.35, -0.95), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92)),
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.42, 0.52, -0.38, -0.52, 4, 24, -0.15, -0.98, -0.1), key(-0.15, 0.4, -0.33, -0.86, 10, 14, -0.15, -0.98, 0),
				key(0, 0.2, -0.28, -1.22, 12, 12, -0.15, -0.98, 0), key(0.12, 0.18, -0.27, -1.28, 12, 12, -0.15, -0.98, 0), key(0.34, 0.36, -0.36, -0.94, 8, 34, -0.15, -0.9, -0.4),
				key(0.7, 0.52, -0.46, -0.83, 3, 98, -0.2, 0.15, -0.95), key(0.86, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92)),
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.42, 0.5, -0.12, -0.6, 4, 138, -0.2, 0.6, -0.75), key(-0.15, 0.36, -0.1, -0.88, 10, 72, -0.2, -0.3, -0.93),
				key(0, 0.2, -0.24, -1.14, 14, 20, -0.2, -0.95, -0.2), key(0.14, 0.16, -0.36, -1.1, 16, -2, -0.2, -0.98, 0.05), key(0.32, 0.2, -0.42, -0.96, 15, 4, -0.2, -0.98, 0),
				key(0.66, 0.44, -0.5, -0.82, 8, 68, -0.2, -0.35, -0.9), key(0.86, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92))},
		// Par-dessus l'épaule ; en biais.
		ToolGestures.PICKAXE, new Curve[] {
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.45, 0.5, -0.16, -0.6, 2, 140, -0.25, 0.6, -0.75), key(-0.2, 0.42, -0.12, -0.84, 8, 88, -0.25, 0, -0.95),
				key(0, 0.22, -0.27, -1.2, 16, 34, -0.28, -0.8, -0.5), key(0.1, 0.2, -0.31, -1.22, 17, 24, -0.28, -0.88, -0.35), key(0.24, 0.23, -0.27, -1.12, 15, 38, -0.28, -0.75, -0.55),
				key(0.6, 0.46, -0.4, -0.88, 6, 92, -0.24, 0.03, -0.95), key(0.82, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92)),
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.45, 0.52, -0.18, -0.62, -8, 130, -0.3, 0.5, -0.8), key(-0.2, 0.46, -0.15, -0.85, -4, 80, -0.35, -0.1, -0.9),
				key(0, 0.18, -0.27, -1.2, 22, 32, -0.45, -0.8, -0.4), key(0.1, 0.15, -0.31, -1.22, 25, 24, -0.45, -0.85, -0.3), key(0.24, 0.19, -0.27, -1.12, 21, 38, -0.42, -0.75, -0.5),
				key(0.6, 0.45, -0.4, -0.88, 7, 92, -0.26, 0.03, -0.95), key(0.82, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92))},
		// De côté ; par-dessus l'épaule.
		ToolGestures.AXE, new Curve[] {
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.45, 0.55, -0.3, -0.6, -50, 64, -0.6, 0.1, -0.8), key(-0.2, 0.46, -0.28, -0.82, -32, 40, -0.85, -0.3, -0.4),
				key(0, 0.12, -0.3, -1.18, 24, 26, -0.95, -0.3, 0), key(0.1, 0.06, -0.32, -1.2, 32, 23, -0.95, -0.3, 0.1), key(0.26, 0.13, -0.3, -1.1, 24, 34, -0.9, -0.35, -0.1),
				key(0.62, 0.44, -0.42, -0.88, 6, 94, -0.35, 0.1, -0.9), key(0.84, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92)),
			Curve.of(key(-1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92), key(-0.45, 0.5, -0.16, -0.6, 2, 140, -0.25, 0.6, -0.75), key(-0.2, 0.42, -0.12, -0.84, 8, 88, -0.25, 0, -0.95),
				key(0, 0.22, -0.27, -1.2, 16, 34, -0.28, -0.8, -0.5), key(0.1, 0.2, -0.31, -1.22, 17, 24, -0.28, -0.88, -0.35), key(0.24, 0.23, -0.27, -1.12, 15, 38, -0.28, -0.75, -0.55),
				key(0.6, 0.46, -0.4, -0.88, 6, 92, -0.24, 0.03, -0.95), key(0.82, 0.48, -0.46, -0.82, 0, 118, -0.24, 0.33, -0.92), key(1, 0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92))});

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
