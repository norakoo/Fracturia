package com.norako.fracturia.client.dimension.sift.entity.sentinel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.sentinel.SentinelDart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dessine un dart de Sentinel : sa feuille, deux fois en croix, qui tourne sur elle-même pointe en avant. */
public final class SentinelDartRenderer extends EntityRenderer<SentinelDart, SentinelDartRenderer.State> {
	private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(Fracturia.id("textures/entity/sift/sentinel/sentinel.png"));
	/** La feuille dans la texture du Sentinel, pointe en haut. */
	private static final float LEFT = 108.0F / 128.0F;
	private static final float RIGHT = 110.0F / 128.0F;
	private static final float TIP = 0.0F;
	private static final float STEM = 8.0F / 64.0F;
	/** Demi-largeur et demi-longueur, en blocs. */
	private static final float WIDTH = 1.0F / 16.0F;
	private static final float LENGTH = 4.0F / 16.0F;
	/** Degrés parcourus par tick. */
	private static final float SPIN = 75.0F;

	public SentinelDartRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(SentinelDart dart, State state, float partialTick) {
		super.extractRenderState(dart, state, partialTick);
		state.yaw = dart.getYRot(partialTick);
		state.pitch = dart.getXRot(partialTick);
		state.spin = (dart.tickCount + partialTick) * SPIN;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		poseStack.rotateDegrees(Axis.YP, state.yaw);
		poseStack.rotateDegrees(Axis.XP, -state.pitch);
		poseStack.rotateDegrees(Axis.ZP, state.spin);
		for (int side = 0; side < 2; side++) {
			poseStack.rotateDegrees(Axis.ZP, 90.0F);
			collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
				vertex(buffer, pose, -WIDTH, -LENGTH, LEFT, STEM, state.lightCoords);
				vertex(buffer, pose, WIDTH, -LENGTH, RIGHT, STEM, state.lightCoords);
				vertex(buffer, pose, WIDTH, LENGTH, RIGHT, TIP, state.lightCoords);
				vertex(buffer, pose, -WIDTH, LENGTH, LEFT, TIP, state.lightCoords);
			});
		}
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float u, float v, int light) {
		buffer.addVertex(pose, x, 0.0F, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	/** Ce qu'il faut savoir d'un dart pour le dessiner. */
	public static final class State extends EntityRenderState {
		private float yaw;
		private float pitch;
		private float spin;
	}
}
