package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** La traînée des armes, sur les joueurs que l'on voit. */
public final class SwingTrailLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public SwingTrailLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		SwingTrail trail = state.getData(SwingTrail.KEY);
		if (trail != null && !state.isInvisible) {
			trail.submit(poseStack, collector);
		}
	}
}
