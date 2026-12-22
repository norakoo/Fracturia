package com.norako.fracturia.client.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.BreezeWindLayer;
import net.minecraft.client.renderer.entity.state.BreezeRenderState;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tourbillon du breeze corrompu. */
@Mixin(BreezeWindLayer.class)
public abstract class CorruptedBreezeWindMixin {
	@ModifyExpressionValue(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/BreezeRenderState;FF)V",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/renderer/entity/layers/BreezeWindLayer;TEXTURE_LOCATION:Lnet/minecraft/resources/Identifier;"))
	private Identifier fracturia$corruptedWind(Identifier texture, PoseStack poseStack, SubmitNodeCollector collector, int light, BreezeRenderState state) {
		CorruptedLook look = CorruptedLook.complete(state);
		return look != null ? look.outer() : texture;
	}
}
