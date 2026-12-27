package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.wave;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/** Immobile, il plante son trident à côté de lui comme un dieu des mers : le corps tourné vers le manche, le regard droit devant. */
final class TridentStance {
	/** Du bout du manche à l'endroit que le jeu met dans sa main, en pixels. */
	private static final double SHAFT = 14;
	/** Où le trident touche le sol. */
	private static final double PLANTED_X = -9.2;
	private static final double PLANTED_Z = -5;
	/** À quelle hauteur sa main serre le manche. */
	private static final double GRIP_HEIGHT = 20.5;
	/** De combien le manche penche vers l'extérieur et vers l'avant. */
	private static final double LEANS_OUT = 0.05;
	private static final double LEANS_AHEAD = 0.04;

	private static final Vector3d ELBOW = new Vector3d(0.75, 0.9, 0.15);
	/** Ses trois pointes s'ouvrent face à celui qui le regarde. */
	private static final Vector3d PRONGS = new Vector3d(-1, 0, -0.3);

	private TridentStance() {
	}

	/** La main qui tient un trident, d'abord la principale ; null s'il n'en a pas. */
	static @Nullable HumanoidArm holding(Player player) {
		if (player.getMainHandItem().getItem() instanceof TridentItem) {
			return player.getMainArm();
		}
		return player.getOffhandItem().getItem() instanceof TridentItem ? player.getMainArm().getOpposite() : null;
	}

	/** Pour un droitier. */
	private static GesturePose stand(double time) {
		double breath = wave(time, 3.6);
		double drift = wave(time - 0.3, 3.6);
		double slow = wave(time, 7.2);
		PlayerPose pose = new PlayerPose().moveHips(0.3 + 0.25 * slow, 0.35 - 0.06 * breath, 0.3)
			.turn(PlayerJoint.HIPS, -2, 30, 0.6 * slow)
			.turn(PlayerJoint.CHEST, -4 - 1.8 * breath, 16 + 0.8 * slow, -0.8 * slow)
			.aimHead(-3 - 0.7 * drift, 0, 0)
			.foot(true, 2.8, -3.8, 0, -6, 0)
			.foot(false, 3.9, 3.2, 0, 50, 0)
			.arm(true, -13 + 1.5 * drift, 15 + 1.5 * breath, 26 + 2 * drift, 0);
		Vector3d up = new Vector3d(-LEANS_OUT, -1, -LEANS_AHEAD).normalize();
		Vector3d foot = new Vector3d(PLANTED_X, 0, PLANTED_Z);
		pose.reach(false, new Vector3d(foot).fma(GRIP_HEIGHT, up), ELBOW);
		return new GesturePose(pose, new GesturePose.Hold(foot.fma(SHAFT, up), up, PRONGS), null);
	}

	/** Le corps, et de combien le trident s'écarte de sa place habituelle, vu du coude. */
	record Shown(PlayerPose body, Matrix4d held) {
	}

	static Shown at(double time, HumanoidArm arm, HeldShape shape) {
		boolean left = arm == HumanoidArm.LEFT;
		GesturePose stand = stand(time);
		return new Shown(left ? stand.body().mirror() : stand.body(), stand.shift(false, left, shape));
	}
}
