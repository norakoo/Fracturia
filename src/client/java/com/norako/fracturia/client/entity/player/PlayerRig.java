package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Ce que le modèle doit montrer pour un joueur à un instant donné.
 *
 * @param places   la place de chaque articulation dans le modèle
 * @param strength de 0, les animations du jeu, à 1, les nôtres
 * @param gaze     à quel point sa tête suit son regard, de 0 à 1
 * @param leftBusy de 0 à 1 : son bras gauche tire à l'arc, frappe ou se protège, le jeu l'anime encore
 * @param rightHeld de combien l'objet de sa main droite s'écarte de sa place habituelle, vu du coude ; null si le jeu le tient seul
 */
public record PlayerRig(Placement[] places, float strength, float gaze, float leftBusy, float rightBusy, @Nullable Matrix4f leftHeld, @Nullable Matrix4f rightHeld) {
	public static final RenderStateDataKey<PlayerRig> KEY = RenderStateDataKey.create(() -> "fracturia:player_rig");

	/** Le sol, dans le modèle du jeu. */
	private static final float GROUND = 24.0F;
	/** Le modèle du joueur est réduit d'autant : 1 bloc = 16 / 0,9375 pixels. */
	private static final float PIXELS_PER_BLOCK = 16.0F / 0.9375F;
	/** Accroupi, le jeu descend tout le corps d'autant. */
	private static final float VANILLA_CROUCH = 0.125F * PIXELS_PER_BLOCK;

	/** Position en pixels, et rotation. */
	record Placement(Vector3f position, Quaternionf rotation) {
		static Placement of(Matrix4d matrix) {
			return new Placement(new Vector3f(matrix.getTranslation(new Vector3d())), new Quaternionf(matrix.getUnnormalizedRotation(new Quaternionf())));
		}

		Placement towards(Placement to, float amount) {
			return new Placement(position.lerp(to.position, amount, new Vector3f()), rotation.slerp(to.rotation, amount, new Quaternionf()));
		}

		static Placement of(ModelPart part) {
			return new Placement(new Vector3f(part.x, part.y, part.z), new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot));
		}

		void applyTo(ModelPart part) {
			Vector3f angles = rotation.getEulerAnglesZYX(new Vector3f());
			part.setPos(position.x, position.y, position.z);
			part.setRotation(angles.x, angles.y, angles.z);
		}
	}

	/** Le point du modèle qui sert de repère à chaque pièce du jeu, vu depuis son articulation : le cou, pour le buste. */
	private static final double NECK = -8.0;

	/** @param vanillaCrouch vrai si le jeu a déjà descendu tout le corps */
	static PlayerRig of(PlayerPose pose, boolean vanillaCrouch, float strength, float gaze, float leftBusy, float rightBusy, @Nullable Matrix4d leftHeld,
		@Nullable Matrix4d rightHeld) {
		Matrix4d[] joints = pose.place();
		double ground = ground(vanillaCrouch);
		for (Matrix4d joint : joints) {
			joint.translateLocal(0, ground, 0);
		}
		joints[PlayerJoint.CHEST.ordinal()].translate(0, NECK, 0);
		// Le jeu range le bassin dans le buste, l'avant-bras dans le bras et le tibia dans la cuisse.
		inside(joints, PlayerJoint.HIPS, PlayerJoint.CHEST);
		inside(joints, PlayerJoint.RIGHT_FOREARM, PlayerJoint.RIGHT_ARM);
		inside(joints, PlayerJoint.LEFT_FOREARM, PlayerJoint.LEFT_ARM);
		inside(joints, PlayerJoint.RIGHT_SHIN, PlayerJoint.RIGHT_LEG);
		inside(joints, PlayerJoint.LEFT_SHIN, PlayerJoint.LEFT_LEG);
		Placement[] places = new Placement[joints.length];
		for (int i = 0; i < places.length; i++) {
			places[i] = Placement.of(joints[i]);
		}
		return new PlayerRig(places, strength, gaze, leftBusy, rightBusy, held(leftHeld, strength), held(rightHeld, strength));
	}

	/** Où est le sol dans le modèle, en pixels. */
	static double ground(boolean vanillaCrouch) {
		return GROUND - (vanillaCrouch ? VANILLA_CROUCH : 0.0F);
	}

	private static void inside(Matrix4d[] joints, PlayerJoint piece, PlayerJoint holder) {
		joints[piece.ordinal()] = new Matrix4d(joints[holder.ordinal()]).invert().mul(joints[piece.ordinal()]);
	}

	/** Le jeu garde ses propres gestes : dans l'eau, sur une monture... */
	private static @Nullable Matrix4f held(@Nullable Matrix4d shift, float strength) {
		if (shift == null || strength <= 0.0F) {
			return null;
		}
		Matrix4d part = GestureFrame.blend(null, shift, strength);
		// Du coude, en pixels, vers la main, en blocs.
		return part == null ? null : new Matrix4f(part.setTranslation(part.getTranslation(new Vector3d()).div(16)));
	}

	/** De combien l'objet de cette main s'écarte de sa place habituelle, vu du coude, ou null si le jeu l'anime. */
	public @Nullable Matrix4f held(HumanoidArm arm) {
		return arm == HumanoidArm.LEFT ? leftHeld : rightHeld;
	}

	Placement place(PlayerJoint joint) {
		return places[joint.ordinal()];
	}

	/** Ce qui est accroché dans son dos ou sur ses épaules suit son buste. @param vanillaCrouch de combien le jeu l'a déjà descendu, en pixels */
	public void followChest(PoseStack poseStack, float vanillaCrouch) {
		Placement chest = new Placement(new Vector3f(), new Quaternionf()).towards(place(PlayerJoint.CHEST), strength);
		Vector3f at = chest.position().div(16.0F);
		poseStack.mulPose(new Matrix4f().translate(at).rotate(chest.rotation()).translate(0.0F, -vanillaCrouch * strength / 16.0F, 0.0F));
	}
}
