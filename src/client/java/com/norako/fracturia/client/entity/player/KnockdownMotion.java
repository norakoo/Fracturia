package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.Curve.smooth;

import com.norako.fracturia.dimension.sift.knockdown.Knockdown;

/** Projeté au sol : il part à la renverse, s'écrase sur le dos, reste sonné, une main sur la tête, puis se relève. */
final class KnockdownMotion {
	private static final double LANDING = Knockdown.LANDING / 20.0;
	/** Il a repris appui sur ses deux pieds, puis il est debout. */
	private static final double ON_FEET = 3.12;
	private static final double PLANTED = 3.32;
	private static final double END = Knockdown.END / 20.0;

	private static final KeyPoses FALL = new KeyPoses(
		key(0,  0, 0.5, 0,  0, 0, 0,  4, 0, 0,  6, 0, 0,  2, 8, 16, 0,  2, 8, 16, 0,  2, 2, 4,  -2, 2, 4),
		key(0.08,  0, -0.5, 0,  6, 0, 2,  24, 0, 0,  26, 0, 0,  -24, 30, 16, 0,  -30, 26, 18, 0,  24, 5, 30,  6, 5, 20),
		key(0.26,  0, 0, 0,  -26, 8, 6,  -10, 4, 3,  24, 0, 0,  66, 38, 26, 0,  80, 30, 34, 0,  36, 9, 24,  16, 8, 38),
		key(0.52,  0, 3, 0,  -62, 14, 10,  -12, 8, 4,  28, -6, 4,  98, 46, 30, 0,  74, 60, 44, 0,  46, 12, 46,  24, 10, 30),
		key(0.74,  0, 8, 0,  -86, 8, 5,  -2, 4, 2,  26, -4, 2,  58, 70, 28, 0,  34, 78, 40, 0,  52, 12, 42,  38, 12, 26),
		key(0.85,  0, 9.7, 0,  -90, 2, 0,  1, 0, 0,  8, 0, 0,  12, 72, 16, 0,  4, 74, 20, 0,  50, 12, 34,  38, 12, 26),
		key(0.95,  0, 8.1, 0,  -95, -2, -1,  9, 0, 0,  -6, 8, 0,  34, 62, 38, 0,  26, 66, 34, 0,  66, 12, 58,  54, 12, 48),
		key(1.12,  0, 9.9, 0,  -90, -3, 0,  9, 0, 0,  19, 20, 0,  10, 64, 10, 0,  9, 58, 12, 0,  20, 11, 38,  4, 11, 8),
		key(1.22,  0, 9.6, 0,  -91, -3, 0,  10, 0, 0,  17, 26, 0,  12, 63, 14, 0,  11, 57, 14, 0,  24, 11, 50,  6, 11, 12),
		key(1.36,  0, 9.9, 0,  -90, -3, 0,  9, 0, 0,  18, 30, 0,  9, 62, 8, 0,  9, 56, 10, 0,  26, 10, 56,  2, 11, 3),
		key(1.75,  0, 9.9, 0,  -90, -3, 0,  11, 0, 0,  19, -24, 0,  9, 62, 8, 0,  11, 52, 16, 0,  30, 10, 62,  2, 11, 3),
		key(2.2,  0, 9.9, 0,  -90, -3, 0,  10, 0, 0,  22, 10, 0,  9, 60, 8, 0,  118, 18, 112, 30,  36, 9, 72,  2, 11, 3),
		key(2.6,  0, 9.9, 0,  -90, -3, 0,  11, 0, 0,  25, -6, 0,  9, 58, 8, 0,  124, 16, 116, 34,  38, 9, 76,  4, 11, 6),
		key(2.9,  0, 9.9, 0,  -90, -2, 0,  17, 0, 0,  35, 0, 0,  3, 44, 10, 0,  27, 40, 40, 10,  44, 8, 86,  24, 9, 50),
		key(3.12,  0, 9.5, 1.0,  -36, 0, 0,  30, 0, 0,  20, 0, 0,  -52, 26, 14, 0,  -50, 26, 14, 0,  78, 8, 118,  66, 8, 110),
		key(3.32,  0, 7.4, 1.2,  28, 0, 0,  30, 6, 0,  -16, 0, 0,  44, 10, 22, 0,  30, 14, 30, 0,  104, 8, 132,  96, 8, 128),
		key(3.54,  0, 2.6, 0.6,  16, 0, 0,  14, 2, 0,  -12, 0, 0,  10, 12, 26, 0,  6, 14, 26, 0,  40, 4, 48,  20, 4, 40),
		key(3.7,  0, 0.1, 0,  2, 0, 0,  3, 0, 0,  0, 0, 0,  1, 7, 14, 0,  0, 7, 14, 0,  6, 3, 10,  -4, 3, 8));

	private KnockdownMotion() {
	}

	/** À quel point ce mouvement commande le corps, de 0 à 1. @param time secondes depuis le choc */
	static double strength(double time) {
		return smooth(time, 0, 0.08) * (1 - smooth(time, END - 0.2, END));
	}

	static PlayerPose at(double time) {
		PlayerPose pose = FALL.at(time);
		double groggy = Math.sin(2 * Math.PI * time / 1.05) * smooth(time, 1.3, 1.6) * (1 - smooth(time, 2.7, 2.9));
		pose.get(PlayerJoint.CHEST).mul(PlayerPose.rotation(2.2 * groggy, 0, 0));
		double planted = smooth(time, ON_FEET, PLANTED);
		if (planted > 0) {
			PlayerPose standing = pose.copy().foot(true, 2.5, -0.9, 0, 9, 0).foot(false, 2.5, 0.9, 0, 12, 0);
			pose = pose.blend(standing, planted);
		}
		if (time > LANDING) {
			// Couché, il repose exactement sur le sol, sauf le temps du rebond et des gestes, où il s'y enfonce un peu.
			double exact = time < 1.12 ? 1 : 1 - 0.75 * smooth(time, 1.12, 1.3) + 0.75 * smooth(time, 2.75, 2.95);
			pose.hips.y -= pose.depthUnderground() * smooth(time, LANDING, LANDING + 0.05) * exact;
		}
		return pose;
	}
}
