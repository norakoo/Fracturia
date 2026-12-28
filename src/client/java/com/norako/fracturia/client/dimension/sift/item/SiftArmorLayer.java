package com.norako.fracturia.client.dimension.sift.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaItems;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Les pièces en relief des armures du Sift, que les textures d'armure du jeu ne savent pas dessiner.
 * Pour l'instant : les deux branches de diapason du casque en Résonite.
 */
public final class SiftArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	private static final Identifier RESONITE = Fracturia.id("textures/entity/equipment/relief/resonite.png");

	private final ModelPart resoniteProngs = prongs();

	private SiftArmorLayer(RenderLayerParent<S, M> renderer) {
		super(renderer);
	}

	/** Ajoute ces pièces à tout ce qui porte une armure : joueurs, zombies, supports d'armure... */
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer.getModel() instanceof HumanoidModel<?>) {
				helper.register(create(renderer));
			}
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static SiftArmorLayer<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> create(LivingEntityRenderer renderer) {
		return new SiftArmorLayer<>(renderer);
	}

	private static ModelPart prongs() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("prongs", CubeListBuilder.create()
			.texOffs(0, 0).addBox(4.6F, -11.5F, -0.6F, 1.2F, 4.0F, 1.2F)
			.texOffs(0, 0).addBox(-5.8F, -11.5F, -0.6F, 1.2F, 4.0F, 1.2F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 16, 16).bakeRoot();
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		if (state.isBaby || !state.headEquipment.is(FracturiaItems.RESONITE_HELMET)) {
			return;
		}
		M model = getParentModel();
		poseStack.pushPose();
		model.root().translateAndRotate(poseStack);
		model.translateToHead(poseStack);
		collector.submitModelPart(resoniteProngs, poseStack, RenderTypes.entityCutout(RESONITE), light, OverlayTexture.NO_OVERLAY, null, -1, state.outlineColor);
		poseStack.popPose();
	}
}
