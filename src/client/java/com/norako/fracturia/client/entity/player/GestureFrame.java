package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.Strikes.OtherHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Un geste à un instant, prêt à être posé sur un joueur.
 *
 * @param acting   le bras qui agit
 * @param right    de combien l'objet de sa main droite s'écarte de sa place habituelle, vu du coude ; null s'il n'en bouge pas
 * @param aim      à quel point les bras suivent son regard vers le haut ou le bas
 * @param through  de 0 à 1 : à quel point il regarde dans une longue-vue
 */
record GestureFrame(PlayerPose body, HumanoidArm acting, @Nullable Matrix4d right, @Nullable Matrix4d left, double aim, OtherHand otherHand, double through) {
	/** Part du regard vertical prise par le dos, et ses limites, en degrés. */
	private static final double BACK_SHARE = 0.35;
	private static final double LEANS_BACK = -16;
	private static final double LEANS_FORWARD = 24;
	/** En marchant, l'autre bras ne suit qu'un peu le geste ; le buste garde une part de celui de la marche. */
	private static final double LOOSE_ARM = 0.25;
	private static final double MOVING_CHEST = 0.8;

	/**
	 * Pose ce geste sur un corps en mouvement.
	 *
	 * @param from   le corps, tel que ses déplacements le placent
	 * @param weight de 0 à 1 : à quel point le geste est là
	 * @param still  de 0 à 1 : à quel point il est immobile, donc libre de bouger ses jambes
	 * @param pitch  son regard, en degrés
	 */
	PlayerPose over(PlayerPose from, double weight, double still, double pitch, double yaw) {
		PlayerPose pose = from.copy();
		double legs = weight * still;
		for (PlayerJoint joint : PlayerJoint.ALL) {
			if (joint != PlayerJoint.CHEST && joint != PlayerJoint.HEAD && !isArm(joint)) {
				pose.get(joint).slerp(body.get(joint), legs);
			}
		}
		pose.hips.lerp(body.hips, legs);
		Quaterniond moving = new Quaterniond(from.get(PlayerJoint.CHEST)).mul(new Quaterniond().slerp(body.facing(PlayerJoint.CHEST), MOVING_CHEST));
		pose.get(PlayerJoint.CHEST).slerp(moving.slerp(body.get(PlayerJoint.CHEST), still), weight);

		HumanoidArm other = acting.getOpposite();
		double otherWeight = weight * (otherHand == OtherHand.LOOSE ? LOOSE_ARM + (1 - LOOSE_ARM) * still : 1);
		moveArm(pose, acting, weight);
		moveArm(pose, other, otherWeight);
		if (aim > 0) {
			aim(pose, weight, otherWeight, pitch, yaw);
		}
		if (otherHand == OtherHand.JOINED) {
			join(pose, other, otherWeight);
		}
		Quaterniond head = from.facing(PlayerJoint.HEAD).slerp(body.facing(PlayerJoint.HEAD), weight);
		return pose.face(PlayerJoint.HEAD, head);
	}

	private static boolean isArm(PlayerJoint joint) {
		return joint.parent == PlayerJoint.CHEST || joint == PlayerJoint.RIGHT_FOREARM || joint == PlayerJoint.LEFT_FOREARM;
	}

	static PlayerJoint shoulder(HumanoidArm arm) {
		return arm == HumanoidArm.LEFT ? PlayerJoint.LEFT_ARM : PlayerJoint.RIGHT_ARM;
	}

	static PlayerJoint elbow(HumanoidArm arm) {
		return arm == HumanoidArm.LEFT ? PlayerJoint.LEFT_FOREARM : PlayerJoint.RIGHT_FOREARM;
	}

	private void moveArm(PlayerPose pose, HumanoidArm arm, double weight) {
		pose.get(shoulder(arm)).slerp(body.get(shoulder(arm)), weight);
		pose.get(elbow(arm)).slerp(body.get(elbow(arm)), weight);
	}

	/** Le buste se tourne vers ce qu'il regarde, le dos se penche un peu, et les bras font le reste depuis l'épaule. */
	private void aim(PlayerPose pose, double weight, double otherWeight, double pitch, double yaw) {
		HumanoidArm other = acting.getOpposite();
		Quaterniond chest = pose.facing(PlayerJoint.CHEST);
		Quaterniond actingArm = pose.facing(shoulder(acting));
		Quaterniond otherArm = pose.facing(shoulder(other));
		double back = Math.clamp(BACK_SHARE * aim * pitch, LEANS_BACK, LEANS_FORWARD);
		pose.face(PlayerJoint.CHEST, PlayerPose.rotation(back * weight, yaw * weight, 0).mul(chest));
		pose.face(shoulder(acting), PlayerPose.rotation(aim * pitch * weight, yaw * weight, 0).mul(actingArm));
		pose.face(shoulder(other), PlayerPose.rotation(aim * pitch * otherWeight, yaw * weight, 0).mul(otherArm));
	}

	/** Remet l'autre main au même endroit de l'objet que dans le geste, malgré le regard. */
	private void join(PlayerPose pose, HumanoidArm other, double weight) {
		Matrix4d[] wanted = body.place();
		Vector3d hand = wanted[elbow(other).ordinal()].transformPosition(new Vector3d(0, PlayerPose.FOREARM, 0));
		wanted[elbow(acting).ordinal()].invert().transformPosition(hand);
		Matrix4d[] now = pose.place();
		now[elbow(acting).ordinal()].transformPosition(hand);
		boolean left = other == HumanoidArm.LEFT;
		Vector3d elbow = now[elbow(other).ordinal()].getTranslation(new Vector3d()).sub(now[shoulder(other).ordinal()].getTranslation(new Vector3d()));
		PlayerPose joined = pose.copy();
		joined.reach(left, hand, new Vector3d(left ? elbow.x : -elbow.x, elbow.y, elbow.z));
		pose.get(shoulder(other)).slerp(joined.get(shoulder(other)), weight);
		pose.get(elbow(other)).slerp(joined.get(elbow(other)), weight);
	}

	/** Passe d'un geste à un autre. */
	GestureFrame blend(GestureFrame to, double amount) {
		if (amount >= 1) {
			return to;
		}
		return new GestureFrame(body.blend(to.body, amount), to.acting, blend(right, to.right, amount), blend(left, to.left, amount), aim + (to.aim - aim) * amount,
			to.otherHand, through + (to.through - through) * amount);
	}

	/** @return à mi-chemin entre deux écarts, null valant aucun */
	static @Nullable Matrix4d blend(@Nullable Matrix4d from, @Nullable Matrix4d to, double amount) {
		if (from == null && to == null) {
			return null;
		}
		Matrix4d start = from == null ? new Matrix4d() : from;
		Matrix4d end = to == null ? new Matrix4d() : to;
		Quaterniond turn = start.getUnnormalizedRotation(new Quaterniond()).slerp(end.getUnnormalizedRotation(new Quaterniond()), amount);
		Vector3d move = start.getTranslation(new Vector3d()).lerp(end.getTranslation(new Vector3d()), amount);
		return new Matrix4d().translationRotate(move, turn);
	}
}
