package com.norako.fracturia.client.dimension.sift.entity.soul;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.soul.WanderingSoul;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/**
 * Dessine une âme : une flamme animée, toujours tournée vers le joueur et toujours lumineuse.
 */
public final class WanderingSoulRenderer extends EntityRenderer<WanderingSoul, WanderingSoulRenderer.State> {
	private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentEmissive(Fracturia.id("textures/entity/sift/soul/soul.png"));
	private static final int FRAMES = 4;
	private static final int TICKS_PER_FRAME = 4;
	private static final float WIDTH = 0.9F;
	private static final float HEIGHT = 1.2F;
	/** À partir de ce nombre d'âmes réunies, la flamme ne grandit plus. */
	private static final float BIGGEST = 60.0F;

	public WanderingSoulRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(WanderingSoul soul, State state, float partialTick) {
		super.extractRenderState(soul, state, partialTick);
		state.frame = (soul.tickCount / TICKS_PER_FRAME + soul.getId()) % FRAMES;
		state.opacity = soul.opacity(partialTick);
		state.scale = 1.0F + 0.8F * Math.min(1.0F, (soul.souls() - 1) / BIGGEST);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		poseStack.rotate(camera.orientation);
		poseStack.scale(WIDTH * state.scale, HEIGHT * state.scale, 1.0F);
		float left = (float) state.frame / FRAMES;
		float right = left + 1.0F / FRAMES;
		int color = ARGB.white(state.opacity);
		collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
			vertex(buffer, pose, -0.5F, -0.5F, left, 1.0F, color);
			vertex(buffer, pose, 0.5F, -0.5F, right, 1.0F, color);
			vertex(buffer, pose, 0.5F, 0.5F, right, 0.0F, color);
			vertex(buffer, pose, -0.5F, 0.5F, left, 0.0F, color);
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
		buffer.addVertex(pose, x, y, 0.0F).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	/** Ce qu'il faut savoir d'une âme pour la dessiner. */
	public static final class State extends EntityRenderState {
		private int frame;
		private float opacity;
		private float scale;
	}
}
