package com.norako.fracturia.client.dimension.end.entity.enderman;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Le corps de l'Enderman, avec la texture du jeu : une nuque, une vraie mâchoire (la seconde boîte de la tête, que le jeu cachait)
 * et des coudes. Les jambes restent d'un seul tenant.
 */
public final class EndermanShape {
	/** Les pièces que le jeu attend sur tout modèle humanoïde. Vides : elles ne dessinent rien. */
	private static final String[] VANILLA_PARTS = {"body", "right_arm", "left_arm", "right_leg", "left_leg"};

	private final Map<EndermanPart, ModelPart> parts = new EnumMap<>(EndermanPart.class);

	public EndermanShape(ModelPart root) {
		for (EndermanPart part : EndermanPart.ALL) {
			ModelPart parent = part.parent == null ? root : parts.get(part.parent);
			if (isDrawn(part)) {
				parts.put(part, parent.getChild(name(part)));
			}
		}
	}

	/** Les yeux et le bloc sont dessinés à part. */
	private static boolean isDrawn(EndermanPart part) {
		return switch (part) {
			case LEFT_EYE, RIGHT_EYE, LEFT_IRIS, RIGHT_IRIS, BLOCK -> false;
			default -> true;
		};
	}

	private static String name(EndermanPart part) {
		return "fracturia_" + part.name().toLowerCase(Locale.ROOT);
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO).addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
		for (String name : VANILLA_PARTS) {
			root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
		}
		Map<EndermanPart, PartDefinition> parts = new EnumMap<>(EndermanPart.class);
		for (EndermanPart part : EndermanPart.ALL) {
			if (isDrawn(part)) {
				PartDefinition parent = part.parent == null ? root : parts.get(part.parent);
				parts.put(part, parent.addOrReplaceChild(name(part), cubes(part), PartPose.offset((float) part.pivot[0], (float) part.pivot[1], (float) part.pivot[2])));
			}
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static CubeListBuilder cubes(EndermanPart part) {
		CubeListBuilder cubes = CubeListBuilder.create();
		return switch (part) {
			case TORSO -> cubes.texOffs(32, 16).addBox(-4, -10, -2, 8, 12, 4);
			case JAW -> cubes.texOffs(0, 16).addBox(-4, -4, -4, 8, 8, 8);
			case HEAD -> cubes.texOffs(0, 0).addBox(-4, -8, -7, 8, 8, 8);
			case RIGHT_ARM -> cubes.texOffs(56, 0).addBox(-1, -2, -1, 2, 15, 2);
			case LEFT_ARM -> cubes.texOffs(56, 0).mirror().addBox(-1, -2, -1, 2, 15, 2);
			case RIGHT_FOREARM -> cubes.texOffs(56, 14).addBox(-1, -1, -1, 2, 16, 2);
			case LEFT_FOREARM -> cubes.texOffs(56, 14).mirror().addBox(-1, -1, -1, 2, 16, 2);
			case RIGHT_LEG -> cubes.texOffs(56, 0).addBox(-1, 0, -1, 2, 30, 2);
			case LEFT_LEG -> cubes.texOffs(56, 0).mirror().addBox(-1, 0, -1, 2, 30, 2);
			default -> cubes;
		};
	}

	public void apply(EndermanRenderState state) {
		EndermanPose pose = poseOf(state);
		parts.forEach((part, model) -> {
			double[] values = pose.get(part);
			model.setPos((float) (part.pivot[0] + values[EndermanPose.X]), (float) (part.pivot[1] + values[EndermanPose.Y]), (float) (part.pivot[2] + values[EndermanPose.Z]));
			model.setRotation((float) values[EndermanPose.PITCH] * Mth.DEG_TO_RAD, (float) values[EndermanPose.YAW] * Mth.DEG_TO_RAD, (float) values[EndermanPose.ROLL] * Mth.DEG_TO_RAD);
			model.xScale = (float) values[EndermanPose.WIDTH];
			model.yScale = (float) values[EndermanPose.HEIGHT];
			model.zScale = (float) values[EndermanPose.DEPTH];
		});
	}

	private static EndermanPose poseOf(EndermanRenderState state) {
		EndermanView view = state.getData(EndermanView.KEY);
		return view != null ? view.pose() : EndermanGestures.CALM.at(0);
	}

	/** Se place au bloc qu'il tient, prêt à dessiner un bloc du jeu. */
	public static void moveToBlock(PoseStack poseStack, EndermanRenderState state) {
		Matrix4f place = poseOf(state).matrices(new Matrix4f().scaling(0.0625F))[EndermanPart.BLOCK.ordinal()];
		poseStack.mulPose(place);
		poseStack.scale(-16.0F, -16.0F, 16.0F);
		poseStack.translate(-0.5F, -0.5F, -0.5F);
	}
}
