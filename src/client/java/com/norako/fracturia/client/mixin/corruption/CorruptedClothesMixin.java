package com.norako.fracturia.client.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vêtements corrompus du vagabond et du squelette des marais. */
@Mixin(SkeletonClothingLayer.class)
public abstract class CorruptedClothesMixin<S extends SkeletonRenderState> {
	private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SkeletonRenderState;FF)V";

	@Shadow
	@Final
	private SkeletonModel<S> layerModel;

	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
		target = "Lnet/minecraft/client/renderer/entity/layers/SkeletonClothingLayer;clothesLocation:Lnet/minecraft/resources/Identifier;"))
	private Identifier fracturia$corruptedClothes(Identifier texture, PoseStack poseStack, SubmitNodeCollector collector, int light, S state) {
		CorruptedLook look = CorruptedLook.complete(state);
		return look != null ? look.outer() : texture;
	}

	@Inject(method = SUBMIT, at = @At("TAIL"))
	private void fracturia$clothesGlow(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot, CallbackInfo ci) {
		CorruptedLook look = CorruptedLook.complete(state);
		if (look != null && !state.isInvisible) {
			collector.order(2).submitModel(this.layerModel, state, poseStack, RenderTypes.eyes(look.outerGlow()),
				light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
