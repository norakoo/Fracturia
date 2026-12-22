package com.norako.fracturia.client.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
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

/** Gelée transparente du slime corrompu. */
@Mixin(SlimeOuterLayer.class)
public abstract class CorruptedSlimeLayerMixin {
	private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SlimeRenderState;FF)V";

	@Shadow
	@Final
	private SlimeModel model;

	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
		target = "Lnet/minecraft/client/renderer/entity/SlimeRenderer;SLIME_LOCATION:Lnet/minecraft/resources/Identifier;"))
	private Identifier fracturia$corruptedJelly(Identifier texture, PoseStack poseStack, SubmitNodeCollector collector, int light, SlimeRenderState state) {
		CorruptedLook look = CorruptedLook.complete(state);
		return look != null ? look.texture() : texture;
	}

	@Inject(method = SUBMIT, at = @At("TAIL"))
	private void fracturia$jellyGlow(PoseStack poseStack, SubmitNodeCollector collector, int light, SlimeRenderState state, float yRot, float xRot, CallbackInfo ci) {
		CorruptedLook look = CorruptedLook.complete(state);
		if (look != null && !state.isInvisible) {
			collector.order(2).submitModel(this.model, state, poseStack, RenderTypes.eyes(look.glow()),
				light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
