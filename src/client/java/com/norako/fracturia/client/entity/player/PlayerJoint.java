package com.norako.fracturia.client.entity.player;

import org.jspecify.annotations.Nullable;

/** Les articulations du joueur. Chacune tourne autour d'un point, donné en pixels depuis l'articulation dont elle dépend. */
enum PlayerJoint {
	HIPS(null, 0, -12, 0),
	CHEST(HIPS, 0, -4, 0),
	HEAD(CHEST, 0, -8, 0),
	RIGHT_ARM(CHEST, -5, -5.7, 0),
	RIGHT_FOREARM(RIGHT_ARM, 0, 4, 0),
	LEFT_ARM(CHEST, 5, -5.7, 0),
	LEFT_FOREARM(LEFT_ARM, 0, 4, 0),
	RIGHT_LEG(HIPS, -1.95, 0, 0),
	RIGHT_SHIN(RIGHT_LEG, 0, 6, 0),
	LEFT_LEG(HIPS, 1.95, 0, 0),
	LEFT_SHIN(LEFT_LEG, 0, 6, 0);

	static final PlayerJoint[] ALL = values();
	static final int COUNT = ALL.length;

	final @Nullable PlayerJoint parent;
	final double x;
	final double y;
	final double z;

	PlayerJoint(@Nullable PlayerJoint parent, double x, double y, double z) {
		this.parent = parent;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/** La même articulation, de l'autre côté du corps. */
	PlayerJoint opposite() {
		return switch (this) {
			case RIGHT_ARM -> LEFT_ARM;
			case LEFT_ARM -> RIGHT_ARM;
			case RIGHT_FOREARM -> LEFT_FOREARM;
			case LEFT_FOREARM -> RIGHT_FOREARM;
			case RIGHT_LEG -> LEFT_LEG;
			case LEFT_LEG -> RIGHT_LEG;
			case RIGHT_SHIN -> LEFT_SHIN;
			case LEFT_SHIN -> RIGHT_SHIN;
			default -> this;
		};
	}
}
