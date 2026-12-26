package com.norako.fracturia.client.mixin.end;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.end.entity.enderman.EndermanShape;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CarriedBlockLayer;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le bloc porté reste entre les mains de l'Enderman. */
@Mixin(CarriedBlockLayer.class)
abstract class CarriedBlockLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EndermanRenderState;FF)V",
		at = @At("HEAD"), cancellable = true)
	private void fracturia$holdInHands(PoseStack poseStack, SubmitNodeCollector collector, int light, EndermanRenderState state, float yRot, float xRot, CallbackInfo info) {
		if (!state.carriedBlock.isEmpty()) {
			poseStack.pushPose();
			EndermanShape.moveToBlock(poseStack, state);
			state.carriedBlock.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		info.cancel();
	}
}
