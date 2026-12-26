package com.norako.fracturia.client.dimension.end.entity.enderman;

import org.jspecify.annotations.Nullable;

/** Les pièces de l'Enderman. Mesures en pixels : y vers le bas, le sol à 24, l'avant vers -z. */
enum EndermanPart {
	ROOT(null, 0, 24, 0),
	TORSO(ROOT, 0, -28, 0, -4, -10, -2, 8, 12, 4),
	NECK(TORSO, 0, -9, 0),
	JAW(NECK, 0, -4, 0),
	HEAD(NECK, 0, 0, 3, -4, -8, -7, 8, 8, 8),
	RIGHT_EYE(HEAD, -2.5, -3.5, -7.03),
	LEFT_EYE(HEAD, 2.5, -3.5, -7.03),
	RIGHT_IRIS(RIGHT_EYE, 0, 0, -0.05),
	LEFT_IRIS(LEFT_EYE, 0, 0, -0.05),
	BLOCK(TORSO, 0, 3, -17, -8, -8, -8, 16, 16, 16),
	RIGHT_ARM(TORSO, -5, -8, 0, -1, -2, -1, 2, 15, 2),
	RIGHT_FOREARM(RIGHT_ARM, 0, 13, 0, -1, -1, -1, 2, 16, 2),
	RIGHT_LEG(ROOT, -2, -30, 0, -1, 0, -1, 2, 30, 2),
	LEFT_ARM(TORSO, 5, -8, 0, -1, -2, -1, 2, 15, 2),
	LEFT_FOREARM(LEFT_ARM, 0, 13, 0, -1, -1, -1, 2, 16, 2),
	LEFT_LEG(ROOT, 2, -30, 0, -1, 0, -1, 2, 30, 2);

	static final EndermanPart[] ALL = values();
	static final int COUNT = ALL.length;

	final @Nullable EndermanPart parent;
	final double[] pivot;
	/** Coin puis taille de ce que sa silhouette dessine, ou {@code null} si elle ne dessine rien. */
	final double @Nullable [] box;

	EndermanPart(@Nullable EndermanPart parent, double x, double y, double z, double... box) {
		this.parent = parent;
		this.pivot = new double[]{x, y, z};
		this.box = box.length == 0 ? null : box;
	}

	/** La même pièce de l'autre côté du corps. */
	EndermanPart mirrored() {
		return switch (this) {
			case RIGHT_EYE -> LEFT_EYE;
			case LEFT_EYE -> RIGHT_EYE;
			case RIGHT_IRIS -> LEFT_IRIS;
			case LEFT_IRIS -> RIGHT_IRIS;
			case RIGHT_ARM -> LEFT_ARM;
			case LEFT_ARM -> RIGHT_ARM;
			case RIGHT_FOREARM -> LEFT_FOREARM;
			case LEFT_FOREARM -> RIGHT_FOREARM;
			case RIGHT_LEG -> LEFT_LEG;
			case LEFT_LEG -> RIGHT_LEG;
			default -> this;
		};
	}
}
