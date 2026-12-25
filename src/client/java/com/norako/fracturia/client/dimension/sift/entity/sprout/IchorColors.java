package com.norako.fracturia.client.dimension.sift.entity.sprout;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** Les couleurs de l'ichor, qui se fondent l'une dans l'autre en boucle. */
public final class IchorColors {
	private static final int[] COLORS = {0xFF4DD2E0, 0xFF3FE09A, 0xFFF4C85C, 0xFFE7A1D9, 0xFFA19AE7};

	private IchorColors() {
	}

	/** Un tour complet des couleurs va de 0 à 1. */
	public static int at(float turn) {
		float place = Mth.positiveModulo(turn, 1.0F) * COLORS.length;
		int index = Math.min((int) place, COLORS.length - 1);
		return ARGB.srgbLerp(Mth.smoothstep(place - index), COLORS[index], COLORS[(index + 1) % COLORS.length]);
	}
}
