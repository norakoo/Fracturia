package com.norako.fracturia.client.mixin.player;

import com.norako.fracturia.client.entity.player.TridentFlight;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le trident part de la main, et non de la tête. */
@Mixin(ThrownTridentRenderer.class)
abstract class ThrownTridentRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/arrow/ThrownTrident;Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;F)V",
		at = @At("TAIL"))
	private void fracturia$leaveHand(ThrownTrident trident, ThrownTridentRenderState state, float partialTicks, CallbackInfo info) {
		Vec3 offset = TridentFlight.offset(trident, partialTicks);
		state.x += offset.x;
		state.y += offset.y;
		state.z += offset.z;
	}
}
