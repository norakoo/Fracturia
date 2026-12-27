package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Un objet et ses mains, vus par ses yeux, en blocs : x à droite, y en haut, z vers lui.
 *
 * @param hold  où sa main serre l'objet, et comment il est tourné
 * @param under la main qui agit, ou null si on ne voit pas de bras, comme dans le jeu
 * @param other l'autre main, ou null si elle ne l'aide pas
 * @param low   de 0 à 1 : ses bras viennent des coins de l'écran, ou d'en dessous de l'objet pour ne pas le cacher
 */
record ItemView(Hold hold, @Nullable Vector3d under, @Nullable Vector3d other, double low) {
	ItemView towards(ItemView to, double amount) {
		return new ItemView(hold.towards(to.hold, amount), between(under, to.under, amount), between(other, to.other, amount), low + (to.low - low) * amount);
	}

	private static @Nullable Vector3d between(@Nullable Vector3d from, @Nullable Vector3d to, double amount) {
		return from == null || to == null ? to : from.lerp(to, amount, new Vector3d());
	}

	/** Pour un gaucher. */
	ItemView mirror() {
		return new ItemView(new Hold(flip(hold.point()), flip(hold.direction()), flip(hold.edge())), under == null ? null : flip(under), other == null ? null : flip(other), low);
	}

	private static Vector3d flip(Vector3d vector) {
		return new Vector3d(-vector.x, vector.y, vector.z);
	}
}
