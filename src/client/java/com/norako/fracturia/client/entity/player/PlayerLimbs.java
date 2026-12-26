package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.mixin.player.ModelPartAccessor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Un modèle de joueur dont la taille, les coudes et les genoux plient. Chaque pièce du jeu est coupée en deux moitiés qui se
 * recouvrent un peu : cela marche pour les skins larges ou fins, leur seconde couche, et toutes les armures.
 */
public final class PlayerLimbs {
	/** Hauteur du pli dans la pièce, et bords de ses deux moitiés. */
	private record Cut(String name, float joint, float upperEnd, float lowerStart) {
	}

	private static final Cut WAIST = new Cut("fracturia_hips", 12.0F, 10.0F, 6.0F);
	private static final Cut ELBOW = new Cut("fracturia_forearm", 4.0F, 6.0F, 2.0F);
	private static final Cut KNEE = new Cut("fracturia_shin", 6.0F, 8.0F, 4.0F);

	/** La moitié du bas est un rien plus fine : là où les deux se recouvrent, une seule se voit. */
	private static final float LOWER_SCALE = 0.998F;
	private static final float HALF_PIXEL = 0.5F;

	/** Une pièce coupée. @param outer sa seconde couche, s'il y en a une ; @param lowerOuter la moitié du bas de cette couche */
	private record Limb(ModelPart upper, ModelPart lower, ModelPart outer, ModelPart lowerOuter) {
		void bend(PlayerRig.Placement place) {
			place.applyTo(lower);
			lowerOuter.visible = outer.visible;
		}

		void straighten() {
			lower.resetPose();
			lowerOuter.visible = outer.visible;
		}
	}

	private final PlayerModel model;
	private final Limb hips;
	private final Limb rightArm;
	private final Limb leftArm;
	private final Limb rightLeg;
	private final Limb leftLeg;

	public PlayerLimbs(PlayerModel model) {
		this.model = model;
		hips = cut(model.body, model.jacket, WAIST);
		rightArm = cut(model.rightArm, model.rightSleeve, ELBOW);
		leftArm = cut(model.leftArm, model.leftSleeve, ELBOW);
		rightLeg = cut(model.rightLeg, model.rightPants, KNEE);
		leftLeg = cut(model.leftLeg, model.leftPants, KNEE);
	}

	private static Limb cut(ModelPart part, ModelPart outer, Cut cut) {
		ModelPart lower = cutPart(part, cut, true);
		ModelPart lowerOuter = cutPart(outer, cut, false);
		lower.setInitialPose(PartPose.offset(0.0F, cut.joint, 0.0F));
		lower.resetPose();
		((ModelPartAccessor) (Object) lower).fracturia$children().put("outer", lowerOuter);
		((ModelPartAccessor) (Object) part).fracturia$children().put(cut.name, lower);
		return new Limb(part, lower, outer, lowerOuter);
	}

	/** Ne garde que le haut de la pièce, et renvoie le bas. @param capped vrai s'il faut fermer la coupure */
	private static ModelPart cutPart(ModelPart part, Cut cut, boolean capped) {
		ModelPartAccessor access = (ModelPartAccessor) (Object) part;
		List<ModelPart.Cube> upper = new ArrayList<>();
		List<ModelPart.Cube> lower = new ArrayList<>();
		for (ModelPart.Cube cube : access.fracturia$cubes()) {
			upper.add(slice(cube, Float.NEGATIVE_INFINITY, cut.upperEnd, 0.0F, 1.0F, capped));
			lower.add(slice(cube, cut.lowerStart, Float.POSITIVE_INFINITY, cut.joint, LOWER_SCALE, capped));
		}
		access.fracturia$setCubes(upper);
		return new ModelPart(lower, new HashMap<>());
	}

	/** La tranche d'un cube entre deux hauteurs. @param origin la hauteur qui devient 0 */
	private static ModelPart.Cube slice(ModelPart.Cube cube, float top, float bottom, float origin, float scale, boolean capped) {
		List<ModelPart.Polygon> faces = new ArrayList<>();
		for (ModelPart.Polygon face : cube.polygons) {
			boolean flat = face.normal().y() != 0.0F;
			if (!flat) {
				faces.add(moved(sliceSide(face, top, bottom), cube, origin, scale));
				continue;
			}
			float height = face.vertices()[0].y();
			if (height >= top && height <= bottom) {
				faces.add(moved(face, cube, origin, scale));
			} else if (capped) {
				faces.add(moved(cap(face, cube, height < top ? top : bottom, height < top), cube, origin, scale));
			}
		}
		EnumSet<Direction> sides = EnumSet.noneOf(Direction.class);
		for (int i = 0; i < faces.size(); i++) {
			sides.add(Direction.values()[i]);
		}
		float minY = Math.max(cube.minY, top);
		float height = Math.min(cube.maxY, bottom) - minY;
		ModelPart.Cube slice = new ModelPart.Cube(0, 0, cube.minX, minY - origin, cube.minZ, cube.maxX - cube.minX, height, cube.maxZ - cube.minZ,
			0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, sides);
		for (int i = 0; i < slice.polygons.length; i++) {
			slice.polygons[i] = faces.get(i);
		}
		return slice;
	}

	/** Raccourcit une face verticale, et sa texture avec elle. */
	private static ModelPart.Polygon sliceSide(ModelPart.Polygon face, float top, float bottom) {
		ModelPart.Vertex[] vertices = new ModelPart.Vertex[face.vertices().length];
		for (int i = 0; i < vertices.length; i++) {
			ModelPart.Vertex vertex = face.vertices()[i];
			vertices[i] = atHeight(face, vertex, Math.clamp(vertex.y(), top, bottom));
		}
		return new ModelPart.Polygon(vertices, face.normal());
	}

	/** Le point d'une face verticale sur la même arête que celui-ci, à une autre hauteur. */
	private static ModelPart.Vertex atHeight(ModelPart.Polygon face, ModelPart.Vertex vertex, float height) {
		for (ModelPart.Vertex other : face.vertices()) {
			if (other.y() != vertex.y() && other.x() == vertex.x() && other.z() == vertex.z()) {
				float part = (height - vertex.y()) / (other.y() - vertex.y());
				return new ModelPart.Vertex(vertex.x(), height, vertex.z(), vertex.u() + part * (other.u() - vertex.u()), vertex.v() + part * (other.v() - vertex.v()));
			}
		}
		return vertex;
	}

	/** Ferme la coupure, avec les couleurs du devant de la pièce à cette hauteur. @param top vrai si c'est le haut de la tranche */
	private static ModelPart.Polygon cap(ModelPart.Polygon end, ModelPart.Cube cube, float height, boolean top) {
		ModelPart.Polygon front = end;
		for (ModelPart.Polygon face : cube.polygons) {
			if (face.normal().z() < 0.0F) {
				front = face;
			}
		}
		ModelPart.Vertex[] vertices = new ModelPart.Vertex[end.vertices().length];
		for (int i = 0; i < vertices.length; i++) {
			ModelPart.Vertex vertex = end.vertices()[i];
			ModelPart.Vertex colour = vertex;
			for (ModelPart.Vertex corner : front.vertices()) {
				if (corner.x() == vertex.x()) {
					colour = atHeight(front, corner, height + (top ? HALF_PIXEL : -HALF_PIXEL));
				}
			}
			vertices[i] = new ModelPart.Vertex(vertex.x(), height, vertex.z(), colour.u(), colour.v());
		}
		return new ModelPart.Polygon(vertices, end.normal());
	}

	private static ModelPart.Polygon moved(ModelPart.Polygon face, ModelPart.Cube cube, float origin, float scale) {
		float middleX = (cube.minX + cube.maxX) / 2.0F;
		float middleZ = (cube.minZ + cube.maxZ) / 2.0F;
		ModelPart.Vertex[] vertices = new ModelPart.Vertex[face.vertices().length];
		for (int i = 0; i < vertices.length; i++) {
			ModelPart.Vertex vertex = face.vertices()[i];
			vertices[i] = new ModelPart.Vertex(middleX + (vertex.x() - middleX) * scale, vertex.y() - origin, middleZ + (vertex.z() - middleZ) * scale,
				vertex.u(), vertex.v());
		}
		return new ModelPart.Polygon(vertices, face.normal());
	}

	/** Remet le corps droit, tel que le jeu le connaît. */
	public void straighten() {
		hips.straighten();
		rightArm.straighten();
		leftArm.straighten();
		rightLeg.straighten();
		leftLeg.straighten();
	}

	/** À appeler une fois le corps animé par le jeu : le remplace par notre pose, en tout ou en partie. @param pitch, yaw son regard, en degrés */
	public void apply(PlayerRig rig, float pitch, float yaw) {
		straighten();
		float strength = rig.strength();
		if (strength <= 0.0F) {
			return;
		}
		PlayerRig.Placement head = rig.place(PlayerJoint.HEAD);
		Quaternionf look = new Quaternionf().rotationZYX(0.0F, yaw * rig.gaze() * Mth.DEG_TO_RAD, pitch * rig.gaze() * Mth.DEG_TO_RAD);
		blend(model.head, new PlayerRig.Placement(head.position(), look.mul(head.rotation())), strength);
		blend(model.body, rig.place(PlayerJoint.CHEST), strength);
		hips.bend(PlayerRig.Placement.of(hips.lower).towards(rig.place(PlayerJoint.HIPS), strength));
		arm(rightArm, rig.place(PlayerJoint.RIGHT_ARM), rig.place(PlayerJoint.RIGHT_FOREARM), strength, rig.rightBusy());
		arm(leftArm, rig.place(PlayerJoint.LEFT_ARM), rig.place(PlayerJoint.LEFT_FOREARM), strength, rig.leftBusy());
		leg(rightLeg, rig.place(PlayerJoint.RIGHT_LEG), rig.place(PlayerJoint.RIGHT_SHIN), strength);
		leg(leftLeg, rig.place(PlayerJoint.LEFT_LEG), rig.place(PlayerJoint.LEFT_SHIN), strength);
	}

	private static void blend(ModelPart part, PlayerRig.Placement place, float strength) {
		PlayerRig.Placement.of(part).towards(place, strength).applyTo(part);
	}

	/** Un bras occupé garde le geste du jeu, mais part de notre épaule. */
	private static void arm(Limb limb, PlayerRig.Placement arm, PlayerRig.Placement forearm, float strength, float busy) {
		PlayerRig.Placement vanilla = PlayerRig.Placement.of(limb.upper);
		PlayerRig.Placement kept = new PlayerRig.Placement(arm.position(), arm.towards(vanilla, busy).rotation());
		vanilla.towards(kept, strength).applyTo(limb.upper);
		limb.bend(PlayerRig.Placement.of(limb.lower).towards(forearm, strength * (1.0F - busy)));
	}

	private static void leg(Limb limb, PlayerRig.Placement leg, PlayerRig.Placement shin, float strength) {
		blend(limb.upper, leg, strength);
		limb.bend(PlayerRig.Placement.of(limb.lower).towards(shin, strength));
	}

	/** À partir de l'épaule, va jusqu'à la main : ce qu'elle tient suit l'avant-bras. @param held l'écart de l'objet, vu du coude */
	public void reachHand(HumanoidArm arm, PoseStack poseStack, @Nullable Matrix4f held) {
		(arm == HumanoidArm.RIGHT ? rightArm : leftArm).lower.translateAndRotate(poseStack);
		if (held != null) {
			poseStack.mulPose(held);
		}
		poseStack.translate(0.0F, -ELBOW.joint / 16.0F, 0.0F);
	}
}
