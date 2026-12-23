package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.entity.WardenMotion;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transmet au modèle le mouvement en cours du Warden. */
@Mixin(WardenRenderer.class)
abstract class WardenRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/warden/Warden;Lnet/minecraft/client/renderer/entity/state/WardenRenderState;F)V",
		at = @At("TAIL"))
	private void fracturia$extractMotion(Warden warden, WardenRenderState state, float partialTicks, CallbackInfo info) {
		WardenMotion.extract(warden, state, partialTicks);
	}
}
