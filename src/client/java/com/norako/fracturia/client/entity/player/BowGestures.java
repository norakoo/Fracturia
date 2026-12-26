package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.smooth;
import static com.norako.fracturia.client.entity.player.KeyGesture.v;

import org.joml.Vector3d;

/** Les gestes de l'arc et de l'arbalète. */
final class BowGestures {
	/** Il commence à tirer la corde, elle est bandée, la flèche part. */
	static final double DRAW_TIME = 0.62;
	static final double DRAWN_TIME = 1.72;
	static final double SHOT_TIME = 1.98;
	/** Arbalète : il commence à tendre la corde, elle est tendue, il a épaulé, le carreau part. */
	static final double WIND_TIME = 0.42;
	static final double WOUND_TIME = 1.42;
	static final double AIM_TIME = 2.3;
	static final double BOLT_TIME = 2.52;

	private static final Vector3d DRAWING_ELBOW = new Vector3d(1, -0.15, 0.5);
	private static final Vector3d WINDING_ELBOW = new Vector3d(0.9, 0.5, 0.3);

	private BowGestures() {
	}

	/** Il lève l'arc, le bande de profil, tremble sous l'effort, puis lâche. */
	static final KeyGesture BOW = new KeyGesture(4.3) {
		@Override
		public GesturePose at(double time) {
			PlayerPose pose = super.at(time).body();
			if (time > DRAW_TIME - 0.12 && time < SHOT_TIME) {
				GesturePose.Hold bow = pose.held(HeldShape.BOW);
				Vector3d back = new Vector3d(bow.edge()).fma(-bow.edge().dot(bow.direction()), bow.direction()).normalize();
				double drawn = smooth(time, DRAW_TIME, DRAWN_TIME);
				pose.reach(true, new Vector3d(bow.point()).fma(-4.6 - 4.6 * drawn, back), DRAWING_ELBOW);
			}
			return new GesturePose(pose);
		}
	}
		.body(0, v(0.2, 1, 0.2), v(6, 6, 0), v(5.6, -13.4, -3.4), null, v(-2.8, 0, 2.8, 0))
		.body(0.3, v(0, 1.2, 0), v(9, -4, 0), v(1.4, -15, -4.4), v(10, 0), v(-2.8, 0, 2.8, 0))
		.body(0.62, v(-0.1, 1.4, -0.2), v(5, -14, 0), v(-2, -19.4, -4.2), v(4, 0), v(-3.4, 0, 3.4, 0))
		.body(1.72, v(0.2, 1.5, 0.3), v(-1, -46, 2), v(-1.4, -21.8, -1), v(0, 0), v(-3.8, 0, 3.8, 0))
		.body(1.97, v(0.3, 1.5, 0.4), v(-2, -48, 2), v(-1.4, -21.9, -1), v(0, 0), v(-3.8, 0, 3.8, 0))
		.body(2.03, v(-0.1, 1.5, -0.2), v(0, -52, 2), v(3.4, -22.6, 2.4), v(0, 0))
		.body(2.15, v(0, 1.5, 0), v(1, -48, 1), v(5.6, -21, 3.2), null, v(-3.8, 0, 3.8, 0))
		.body(2.44, v(0.1, 1.6, 0), v(9, -10, 0), v(3.4, -15.4, -2.4), v(6, 0), v(-3.6, 0.6, 3.2, 0))
		.body(2.78, v(-0.3, 2.8, -0.6), v(13, -16, -3), v(-1.4, -17.6, -4), v(3, 0), v(-4.8, 0, 3.6, 0))
		.body(3.18, v(-0.3, 3.3, -0.5), v(11, -38, -5), v(-1.2, -19.6, -2.4), v(0, 0), v(-5, 0, 3.8, 0))
		.body(3.24, v(-0.5, 3.3, -0.9), v(12, -43, -5), v(3.4, -20.4, 1.4))
		.body(3.38, v(-0.4, 3.1, -0.6), v(12, -38, -4), v(5.4, -18.6, 2), null, v(-5, 0, 3.8, 0))
		.body(3.75, v(0.1, 1.5, 0), v(8, 0, 0), v(5.8, -13.8, -2.4), null, v(-3.2, 0.8, 3, 0))
		.arm(0, 0.049, 0.176, -0.147, 0.972, -63.2, 2.9)
		.arm(0.3, 0.1, 0.07, -0.181, 0.976, -87.3, 11)
		.arm(0.62, -0.094, 0.118, -0.196, 0.969, -86.9, -0.1)
		.arm(1.72, -0.02, 0.456, -0.216, 0.863, -104.8, -5.1)
		.arm(1.97, -0.01, 0.48, -0.216, 0.85, -106.3, -4.7)
		.arm(2.03, -0.048, 0.547, -0.256, 0.796, -100.6, -10)
		.arm(2.15, -0.045, 0.553, -0.266, 0.788, -87.8, -14)
		.arm(2.44, 0.244, 0.053, -0.184, 0.951, -105.2, 20)
		.arm(2.78, 0.155, -0.029, -0.205, 0.966, -125, 23.2)
		.arm(3.18, 0.038, 0.146, -0.196, 0.969, -125.1, 25.6)
		.arm(3.24, 0.095, 0.196, -0.187, 0.958, -125, 30.5)
		.arm(3.38, 0.246, 0.138, -0.174, 0.944, -125.1, 32.2)
		.arm(3.75, 0.073, 0.185, -0.171, 0.965, -70.6, 5.5);

	/** Le pied dans l'étrier, il tend la corde, épaule et tire. */
	static final KeyGesture CROSSBOW = new KeyGesture(4) {
		@Override
		public GesturePose at(double time) {
			PlayerPose pose = super.at(time).body();
			pose.reach(true, hand(time), WINDING_ELBOW);
			return new GesturePose(pose);
		}
	}
		.body(0, v(0.2, 1, 0.1), v(6, 6, 0), v(5.6, -13.6, -3.6), null, v(-2.8, 0, 2.8, 0))
		.body(0.3, v(-0.2, 3, -0.2), v(24, -2, 0), v(-0.6, -7, -7), v(22, 0), v(-3.4, 0, 2.8, 0))
		.body(0.42, v(-0.2, 3.9, -0.3), v(31, 0, 0), v(-1, -6.8, -6.6), v(28, 0), v(-3.4, 0, 2.8, 0))
		.body(1, v(-0.1, 3.3, 0.1), v(26, 3, 1), v(-0.9, -9.6, -6.2), v(26, 0), v(-3.4, 0, 2.8, 0))
		.body(1.42, v(0.1, 2.4, 0.6), v(17, 8, 2), v(-0.8, -12.6, -5.8), v(18, 0), v(-3.4, 0, 2.8, 0))
		.body(1.52, v(0, 2.6, 0.4), v(18, 6, 1), v(1.2, -13.4, -5), v(12, 0))
		.body(1.78, v(0.1, 1.5, 0.1), v(9, 4, 0), v(2.4, -15.6, -6.6), v(6, 0), v(-3.4, 0.6, 3, 0))
		.body(2.1, v(0, 1.6, 0), v(5, 14, -2), v(-1.2, -19.4, -10.2), v(4, 2, 6), v(-4.4, 0, 3.6, 0))
		.body(2.5, v(-0.1, 1.7, -0.1), v(6, 15, -2), v(-1.2, -19.6, -10.4), v(4, 2, 6), v(-4.4, 0, 3.6, 0))
		.body(2.57, v(0.4, 1.4, 1), v(-5, 24, 0), v(-1.6, -21.6, -8.4), v(-4, 2, 4))
		.body(2.76, v(0, 1.7, 0), v(6, 14, -2), v(-1.2, -19.2, -10), v(3, 2, 5), v(-4.4, 0, 3.6, 0))
		.body(3, v(0, 1.6, 0), v(5, 13, -1), v(-1, -18.6, -10), v(0, -6, 0), v(-4.4, 0, 3.6, 0))
		.body(3.5, v(0.2, 1.1, 0.1), v(6, 8, 0), v(4.6, -14.4, -5), v(0, 0, 0), v(-3, 0.7, 3, 0))
		.arm(0, 0.011, 0.864, -0.466, 0.192, -4, -2.1)
		.arm(0.3, -0.095, 0.738, -0.665, 0.066, -46.4, 8.2)
		.arm(0.42, -0.084, 0.719, -0.684, 0.091, -47.8, 9.2)
		.arm(1, -0.08, 0.722, -0.677, 0.122, -45.8, 10)
		.arm(1.42, -0.045, 0.778, -0.616, 0.112, -33, 7.2)
		.arm(1.52, -0.061, 0.798, -0.592, 0.097, -29.8, 7.2)
		.arm(1.78, -0.012, 0.722, -0.69, 0.05, -34, -1.8)
		.arm(2.1, 0.024, 0.275, -0.956, 0.101, -69.9, 4.1)
		.arm(2.5, 0.035, 0.334, -0.936, 0.101, -58.9, 3.9)
		.arm(2.57, 0.1, 0.316, -0.943, 0.016, -61.1, -2.2)
		.arm(2.76, 0.015, 0.209, -0.972, 0.105, -78.6, 3.7)
		.arm(3, 0.002, 0.324, -0.941, 0.097, -69.1, 3.6)
		.arm(3.5, 0.044, 0.757, -0.649, 0.064, -26.8, -7.9);
}
