package com.norako.fracturia.dimension.sift.entity.sentinel;

import net.minecraft.world.phys.Vec3;

/**
 * Les deux darts lâchés par un même coup de tête, dans l'ordre du barrage. Chacun part de l'endroit
 * où se trouve la feuille qui s'envole dans l'animation, dans la direction où elle pointe.
 */
enum DartSalvo {
	SIDES(14, new Dart(0.29, 1.06, 0.54, 54, 17), new Dart(-0.38, 1.24, 0.01, -102, 29)),
	LEFT_BACK(19, new Dart(0.69, 1.11, 0.24, 102, 29), new Dart(-0.08, 0.89, 0.84, -54, 17)),
	RIGHT_BACK(24, new Dart(0.59, 1.22, 0.30, 54, 17), new Dart(-0.17, 1.43, -0.30, -102, 29)),
	FRONT(29, new Dart(0.25, 1.04, 0.48, 24, 5), new Dart(-0.19, 1.32, 0.02, -148, 51)),
	FRONT_RIGHT(34, new Dart(-0.60, 1.10, 0.27, -24, 5), new Dart(-0.08, 1.42, -0.26, 148, 51)),
	FRONT_LEFT(38, new Dart(0.60, 1.09, 0.27, 24, 5), new Dart(0.08, 1.41, -0.26, -148, 51));

	private final int tick;
	private final Dart[] darts;

	DartSalvo(int tick, Dart... darts) {
		this.tick = tick;
		this.darts = darts;
	}

	/** Moment du barrage où elle part (l'animation a deux ticks de retard chez le joueur). */
	int tick() {
		return tick;
	}

	Dart[] darts() {
		return darts;
	}

	/**
	 * Un dart au départ, vu depuis le Sentinel.
	 *
	 * @param left   distance vers sa gauche, en blocs
	 * @param height hauteur au-dessus du sol
	 * @param front  distance vers l'avant
	 * @param turn   direction, en degrés vers sa gauche depuis l'avant
	 * @param lift   direction, en degrés vers le haut
	 */
	record Dart(double left, double height, double front, float turn, float lift) {
		Vec3 position(Sentinel sentinel) {
			Vec3 ahead = Vec3.directionFromRotation(0.0F, sentinel.yBodyRot);
			Vec3 side = Vec3.directionFromRotation(0.0F, sentinel.yBodyRot - 90.0F);
			return sentinel.position().add(ahead.scale(front)).add(side.scale(left)).add(0.0, height, 0.0);
		}

		Vec3 direction(Sentinel sentinel) {
			return Vec3.directionFromRotation(-lift, sentinel.yBodyRot - turn);
		}
	}
}
