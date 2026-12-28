package com.norako.fracturia.client.dimension.sift.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.item.SiftiteTuning;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;

/**
 * Les pièces en relief des armures du Sift, que les textures d'armure du jeu ne savent pas dessiner :
 * les branches de diapason du casque en Résonite, les cornes et les épaules en cristal de la Siftite.
 */
public final class SiftArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	private static final Identifier RESONITE = Fracturia.id("textures/entity/equipment/relief/resonite.png");
	private static final Identifier SIFTITE = Fracturia.id("textures/entity/equipment/relief/siftite.png");
	/** Le cristal éclaire un peu, puis de plus en plus à chaque accord. */
	private static final int[] CRYSTAL_LIGHT = {5, 8, 11, 15};
	/** Où commence le cristal dans la texture de la Siftite. */
	private static final int CRYSTAL_U = 16;

	private final ModelPart resoniteProngs = bake(16, CubeListBuilder.create()
		.texOffs(0, 0).addBox(4.6F, -11.5F, -0.6F, 1.2F, 4.0F, 1.2F)
		.texOffs(0, 0).addBox(-5.8F, -11.5F, -0.6F, 1.2F, 4.0F, 1.2F));
	private final ModelPart hornBases = bake(32, CubeListBuilder.create()
		.texOffs(0, 0).addBox(5.0F, -8.0F, -1.0F, 2.0F, 3.0F, 2.0F)
		.texOffs(0, 0).addBox(-7.0F, -8.0F, -1.0F, 2.0F, 3.0F, 2.0F));
	private final ModelPart horns = bake(32, CubeListBuilder.create()
		.texOffs(CRYSTAL_U, 0).addBox(6.2F, -12.0F, -0.8F, 1.6F, 5.0F, 1.6F)
		.texOffs(CRYSTAL_U, 0).addBox(6.6F, -14.4F, -0.4F, 0.9F, 2.4F, 0.9F)
		.texOffs(CRYSTAL_U, 0).addBox(-7.8F, -12.0F, -0.8F, 1.6F, 5.0F, 1.6F)
		.texOffs(CRYSTAL_U, 0).addBox(-7.5F, -14.4F, -0.4F, 0.9F, 2.4F, 0.9F));
	/** Les épaules bougent avec les bras : une pièce de chaque côté. */
	private final ModelPart leftShoulder = bake(32, CubeListBuilder.create()
		.texOffs(0, 0).addBox(1.0F, -5.0F, -1.5F, 3.0F, 2.0F, 3.0F));
	private final ModelPart rightShoulder = bake(32, CubeListBuilder.create()
		.texOffs(0, 0).addBox(-4.0F, -5.0F, -1.5F, 3.0F, 2.0F, 3.0F));
	private final ModelPart leftCrystals = bake(32, CubeListBuilder.create()
		.texOffs(CRYSTAL_U, 0).addBox(2.4F, -8.5F, -0.8F, 1.6F, 4.0F, 1.6F)
		.texOffs(CRYSTAL_U, 0).addBox(0.8F, -7.1F, 0.2F, 1.3F, 2.6F, 1.3F));
	private final ModelPart rightCrystals = bake(32, CubeListBuilder.create()
		.texOffs(CRYSTAL_U, 0).addBox(-4.0F, -8.5F, -0.8F, 1.6F, 4.0F, 1.6F)
		.texOffs(CRYSTAL_U, 0).addBox(-2.1F, -7.1F, 0.2F, 1.3F, 2.6F, 1.3F));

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

	/** Toutes ces textures font 16 pixels de haut. */
	private static ModelPart bake(int textureWidth, CubeListBuilder cubes) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("piece", cubes, PartPose.ZERO);
		return LayerDefinition.create(mesh, textureWidth, 16).bakeRoot();
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		if (state.isBaby) {
			return;
		}
		if (state.headEquipment.is(FracturiaItems.RESONITE_HELMET)) {
			poseStack.pushPose();
			moveToHead(poseStack);
			piece(collector, poseStack, resoniteProngs, RESONITE, light, state);
			poseStack.popPose();
		} else if (state.headEquipment.is(FracturiaItems.SIFTITE_HELMET)) {
			poseStack.pushPose();
			moveToHead(poseStack);
			piece(collector, poseStack, hornBases, SIFTITE, light, state);
			piece(collector, poseStack, horns, SIFTITE, crystalLight(light, state.headEquipment), state);
			poseStack.popPose();
		}
		if (state.chestEquipment.is(FracturiaItems.SIFTITE_CHESTPLATE)) {
			int crystalLight = crystalLight(light, state.chestEquipment);
			shoulder(poseStack, collector, getParentModel().leftArm, leftShoulder, leftCrystals, light, crystalLight, state);
			shoulder(poseStack, collector, getParentModel().rightArm, rightShoulder, rightCrystals, light, crystalLight, state);
		}
	}

	private void moveToHead(PoseStack poseStack) {
		getParentModel().root().translateAndRotate(poseStack);
		getParentModel().translateToHead(poseStack);
	}

	private void shoulder(PoseStack poseStack, SubmitNodeCollector collector, ModelPart arm, ModelPart metal, ModelPart crystals, int light, int crystalLight, S state) {
		poseStack.pushPose();
		getParentModel().root().translateAndRotate(poseStack);
		arm.translateAndRotate(poseStack);
		piece(collector, poseStack, metal, SIFTITE, light, state);
		piece(collector, poseStack, crystals, SIFTITE, crystalLight, state);
		poseStack.popPose();
	}

	private static int crystalLight(int light, ItemStack stack) {
		return LightCoordsUtil.lightCoordsWithEmission(light, CRYSTAL_LIGHT[SiftiteTuning.levelOf(stack)]);
	}

	private static void piece(SubmitNodeCollector collector, PoseStack poseStack, ModelPart part, Identifier texture, int light, HumanoidRenderState state) {
		collector.submitModelPart(part, poseStack, RenderTypes.entityCutout(texture), light, OverlayTexture.NO_OVERLAY, null, -1, state.outlineColor);
	}
}
