package com.norako.fracturia.client.mixin.end;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnderEyesLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import org.spongepowered.asm.mixin.Mixin;

/** Les yeux fixes du jeu laissent la place à des yeux qui clignent et regardent. */
@Mixin(EnderEyesLayer.class)
abstract class EndermanEyesMixin extends EyesLayer<EndermanRenderState, EndermanModel<EndermanRenderState>> {
	private EndermanEyesMixin(RenderLayerParent<EndermanRenderState, EndermanModel<EndermanRenderState>> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, EndermanRenderState state, float yRot, float xRot) {
	}
}
