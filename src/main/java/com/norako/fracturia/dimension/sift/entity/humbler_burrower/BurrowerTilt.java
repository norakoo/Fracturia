package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** L'inclinaison d'un Humbler Burrower, chez le joueur seulement : à la verticale dans une paroi, penché sur une pente. */
final class BurrowerTilt {
	private static final float WALL = 90.0F;
	private static final float MAX_SLOPE = 45.0F;
	/** Il compare la hauteur du sol à cette distance devant et derrière lui. */
	private static final double HALF_LENGTH = 1.7;
	/** Part du chemin parcourue à chaque tick. */
	private static final float SPEED = 0.35F;

	private float angle;
	private float oldAngle;

	void tick(HumblerBurrower burrower, BurrowerDirt dirt) {
		oldAngle = angle;
		float wanted = switch (burrower.climbing()) {
			case UP -> WALL;
			case DOWN -> -WALL;
			case NONE -> slope(burrower, dirt);
		};
		angle += (wanted - angle) * SPEED;
	}

	/** En degrés : positif quand sa tête est plus haute que sa queue. */
	float angle(float partialTick) {
		return Mth.lerp(partialTick, oldAngle, angle);
	}

	private static float slope(HumblerBurrower burrower, BurrowerDirt dirt) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, burrower.yBodyRot).scale(HALF_LENGTH);
		double middle = burrower.getY();
		double front = dirt.height(burrower.position().add(ahead), middle);
		double back = dirt.height(burrower.position().subtract(ahead), middle);
		float slope = (float) (Mth.atan2(front - back, 2.0 * HALF_LENGTH) * Mth.RAD_TO_DEG);
		return Mth.clamp(slope, -MAX_SLOPE, MAX_SLOPE);
	}
}
