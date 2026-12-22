package com.norako.fracturia.client.mixin.corruption;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.BreezeEyesLayer;
import net.minecraft.client.renderer.entity.state.BreezeRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les yeux jaunes du breeze laissent la place à ceux de sa texture corrompue. */
@Mixin(BreezeEyesLayer.class)
public abstract class CorruptedBreezeEyesMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/BreezeRenderState;FF)V",
		at = @At("HEAD"), cancellable = true)
	private void fracturia$hideEyes(PoseStack poseStack, SubmitNodeCollector collector, int light, BreezeRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (CorruptedLook.complete(state) != null) {
			ci.cancel();
		}
	}
}
