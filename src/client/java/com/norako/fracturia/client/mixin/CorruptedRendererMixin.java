package com.norako.fracturia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.corruption.CorruptedLook;
import com.norako.fracturia.corruption.CorruptionRevival;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Donne leur texture et leur lueur aux créatures corrompues, quel que soit leur modèle. */
@Mixin(LivingEntityRenderer.class)
public abstract class CorruptedRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
	@Shadow
	protected M model;

	@Shadow
	protected abstract boolean isBodyVisible(S state);

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void fracturia$extractLook(T entity, S state, float partialTicks, CallbackInfo ci) {
		state.setData(CorruptedLook.KEY, CorruptedLook.of(entity, partialTicks));
		if (CorruptionRevival.isReviving(entity)) {
			state.deathTime = fracturia$lyingTime(CorruptionRevival.progress(entity, partialTicks));
		}
	}

	/** Reprend l'animation de mort : la créature tombe, reste au sol, puis se relève. */
	@Unique
	private static float fracturia$lyingTime(float progress) {
		float lying = Math.min(progress / 0.2f, (1.0f - progress) / 0.25f);
		return lying <= 0.0f ? 0.0f : 1.0f + 13.0f * Math.min(lying, 1.0f);
	}

	@ModifyExpressionValue(method = "getRenderType", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getTextureLocation(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/Identifier;"))
	private Identifier fracturia$corruptedTexture(Identifier texture, S state) {
		CorruptedLook look = state.getData(CorruptedLook.KEY);
		return look != null && look.alpha() >= 1.0f ? look.texture() : texture;
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"))
	private void fracturia$glow(S state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		CorruptedLook look = state.getData(CorruptedLook.KEY);
		if (look != null && this.isBodyVisible(state)) {
			int fade = ARGB.white(look.alpha());
			if (look.alpha() < 1.0f) {
				collector.order(1).submitModel(this.model, state, poseStack, RenderTypes.entityTranslucent(look.texture()),
					state.lightCoords, OverlayTexture.NO_OVERLAY, fade, null, state.outlineColor);
			}
			collector.order(2).submitModel(this.model, state, poseStack, RenderTypes.eyes(look.glow()),
				state.lightCoords, OverlayTexture.NO_OVERLAY, fade, null, state.outlineColor);
		}
	}
}
