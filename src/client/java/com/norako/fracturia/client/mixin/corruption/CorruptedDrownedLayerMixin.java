package com.norako.fracturia.client.mixin.corruption;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les vêtements du noyé corrompu font partie de sa texture : la couche normale cacherait le Sculk. */
@Mixin(DrownedOuterLayer.class)
public abstract class CorruptedDrownedLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ZombieRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void fracturia$hideClothes(PoseStack poseStack, SubmitNodeCollector collector, int light, ZombieRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (CorruptedLook.complete(state) != null) {
			ci.cancel();
		}
	}
}
