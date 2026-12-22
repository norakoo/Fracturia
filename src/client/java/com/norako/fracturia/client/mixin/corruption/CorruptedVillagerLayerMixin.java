package com.norako.fracturia.client.mixin.corruption;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un zombie villageois corrompu perd ses habits de métier, qui cacheraient le Sculk. */
@Mixin(VillagerProfessionLayer.class)
public abstract class CorruptedVillagerLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void fracturia$hideClothes(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (CorruptedLook.complete(state) != null) {
			ci.cancel();
		}
	}
}
