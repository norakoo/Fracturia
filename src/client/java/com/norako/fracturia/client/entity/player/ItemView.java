package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Un objet et ses mains, vus par ses yeux, en blocs : x à droite, y en haut, z vers lui.
 *
 * @param hold  où sa main serre l'objet, et comment il est tourné
 * @param under la main qui agit
 * @param other l'autre main, ou null si elle ne l'aide pas
 * @param low   de 0 à 1 : ses bras viennent des coins de l'écran, ou d'en dessous de l'objet pour ne pas le cacher
 */
record ItemView(Hold hold, Vector3d under, @Nullable Vector3d other, double low) {
	/** Pour {@link #low} : le bras part de l'épaule et plie au coude, il accompagne tout le geste. */
	static final double FROM_SHOULDER = 2;

	ItemView towards(ItemView to, double amount) {
		Vector3d helping = other == null || to.other == null ? to.other : other.lerp(to.other, amount, new Vector3d());
		return new ItemView(hold.towards(to.hold, amount), under.lerp(to.under, amount, new Vector3d()), helping, low == FROM_SHOULDER || to.low == FROM_SHOULDER ? to.low : low + (to.low - low) * amount);
	}

	/** Pour un gaucher. */
	ItemView mirror() {
		return new ItemView(new Hold(flip(hold.point()), flip(hold.direction()), flip(hold.edge())), flip(under), other == null ? null : flip(other), low);
	}

	private static Vector3d flip(Vector3d vector) {
		return new Vector3d(-vector.x, vector.y, vector.z);
	}
}
