package com.norako.fracturia.client.mixin.corruption;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les yeux brillants de Minecraft (araignées, Enderman) laissent la place à ceux de la texture corrompue. */
@Mixin(EyesLayer.class)
public abstract class CorruptedEyesLayerMixin {
	@Inject(method = "submit", at = @At("HEAD"), cancellable = true)
	private void fracturia$hideEyes(PoseStack poseStack, SubmitNodeCollector collector, int light, EntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (CorruptedLook.complete(state) != null) {
			ci.cancel();
		}
	}
}
