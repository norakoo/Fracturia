package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import com.norako.fracturia.client.entity.player.Strikes.Strike;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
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
	private static final double[] SWORD_REST = {0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9};
	private static final double[] PICKAXE_REST = {0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85};
	private static final double[] BOW_REST = {0.42, -0.44, -0.86, 24, 74, -0.2, 0, -1};

	/** Les coups : -1 au début de l'élan, 0 à l'impact, 1 de retour en garde. */
	private static final Map<Gesture, Curve[]> STRIKES = Map.of(
		// Taille de droite à gauche ; revers ; estoc ; grand coup par-dessus.
		WeaponGestures.SWORD, new Curve[] {
			Curve.of(key(-1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9), key(-0.45, 0.46, -0.12, -0.68, -32, 66, -0.6, -0.2, -0.8), key(-0.18, 0.34, -0.1, -0.88, -8, 52, -0.7, -0.5, -0.4),
				key(0, 0.1, -0.22, -1.02, 30, 26, -0.75, -0.65, 0), key(0.15, -0.12, -0.36, -0.95, 68, 4, -0.6, -0.8, 0.1), key(0.32, -0.26, -0.44, -0.8, 92, -8, -0.4, -0.9, 0.3),
				key(0.68, 0.1, -0.52, -0.72, 50, 30, -0.4, -0.7, -0.4), key(1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9)),
			Curve.of(key(-1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9), key(-0.42, -0.2, -0.36, -0.78, 88, 14, 0.4, 0.9, 0.2), key(-0.15, -0.06, -0.32, -0.95, 58, 20, 0.9, 0.6, -0.2),
				key(0, 0.14, -0.24, -1.02, 16, 30, 0.9, 0.35, 0.1), key(0.15, 0.36, -0.16, -0.95, -22, 40, 0.8, 0.5, 0.3), key(0.34, 0.46, -0.16, -0.8, -45, 52, 0.5, 0.5, 0.6),
				key(0.68, 0.48, -0.36, -0.76, -8, 56, 0, -0.2, -0.9), key(1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9)),
			Curve.of(key(-1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9), key(-0.42, 0.46, -0.34, -0.62, 10, 14, -0.3, -0.9, -0.2), key(-0.15, 0.36, -0.26, -0.85, 14, 8, -0.4, -0.9, 0),
				key(0, 0.2, -0.32, -1.1, 16, 22, -0.6, -0.8, 0), key(0.12, 0.18, -0.31, -1.15, 16, 23, -0.6, -0.8, 0), key(0.34, 0.3, -0.36, -0.9, 14, 26, -0.5, -0.8, -0.3),
				key(0.7, 0.41, -0.38, -0.8, 14, 42, -0.35, -0.5, -0.8), key(1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9)),
			Curve.of(key(-1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9), key(-0.42, 0.36, 0, -0.62, 8, 100, -0.5, 0.1, -0.9), key(-0.15, 0.3, 0.02, -0.85, 10, 72, -0.5, -0.3, -0.9),
				key(0, 0.18, -0.18, -1.05, 18, 30, -0.6, -0.8, -0.2), key(0.14, 0.12, -0.4, -1.02, 24, -6, -0.6, -0.8, 0.1), key(0.34, 0.12, -0.5, -0.86, 26, -14, -0.6, -0.8, 0.1),
				key(0.7, 0.32, -0.5, -0.76, 18, 28, -0.4, -0.6, -0.7), key(1, 0.42, -0.4, -0.78, 14, 52, -0.3, -0.3, -0.9))},
		// Par-dessus l'épaule ; depuis la droite ; depuis la gauche.
		ToolGestures.PICKAXE, new Curve[] {
			Curve.of(key(-1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85), key(-0.42, 0.42, -0.08, -0.68, 2, 92, -0.45, 0.1, -0.9), key(-0.18, 0.38, -0.06, -0.85, 6, 74, -0.45, -0.2, -0.9),
				key(0, 0.24, -0.26, -1.05, 20, 30, -0.6, -0.8, -0.1), key(0.1, 0.22, -0.31, -1.07, 22, 20, -0.6, -0.8, -0.1), key(0.24, 0.24, -0.27, -1.02, 21, 30, -0.6, -0.8, -0.2),
				key(0.62, 0.38, -0.38, -0.86, 21, 52, -0.55, -0.4, -0.7), key(1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85)),
			Curve.of(key(-1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85), key(-0.42, 0.5, -0.12, -0.72, -22, 78, -0.6, -0.1, -0.8), key(-0.18, 0.42, -0.12, -0.88, -8, 62, -0.7, -0.3, -0.6),
				key(0, 0.18, -0.26, -1.05, 30, 30, -0.85, -0.55, 0), key(0.1, 0.14, -0.3, -1.06, 35, 22, -0.85, -0.55, 0), key(0.24, 0.18, -0.27, -1, 32, 30, -0.8, -0.55, -0.2),
				key(0.62, 0.37, -0.38, -0.86, 25, 52, -0.6, -0.3, -0.7), key(1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85)),
			Curve.of(key(-1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85), key(-0.42, 0.3, -0.06, -0.7, 26, 90, -0.3, 0.1, -0.9), key(-0.18, 0.3, -0.06, -0.86, 22, 72, -0.3, -0.3, -0.9),
				key(0, 0.26, -0.27, -1.05, 14, 30, -0.4, -0.9, -0.1), key(0.1, 0.25, -0.32, -1.07, 14, 20, -0.4, -0.9, -0.1), key(0.24, 0.27, -0.28, -1, 15, 30, -0.4, -0.9, -0.2),
				key(0.62, 0.39, -0.38, -0.86, 20, 52, -0.45, -0.4, -0.7), key(1, 0.44, -0.42, -0.78, 22, 60, -0.5, -0.1, -0.85))});

	private WieldView() {
	}

	/** Comment il tient cet objet quand il ne fait rien ; null si le jeu le montre à sa façon. */
	static @Nullable ItemView rest(ItemStack item, boolean left) {
		double[] pose = item.is(ItemTags.SWORDS) ? SWORD_REST : item.is(ItemTags.PICKAXES) ? PICKAXE_REST : item.getItem() instanceof BowItem ? BOW_REST : null;
		return pose == null ? null : view(pose, left);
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
