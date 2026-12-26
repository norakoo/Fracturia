package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur projeté au sol ne tourne plus la tête. */
@Mixin(MouseHandler.class)
abstract class KnockdownLookMixin {
	@Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
	private void fracturia$cannotLook(double mousea, CallbackInfo info) {
		if (KnockdownView.isLocalPlayerDown()) {
			info.cancel();
		}
	}
}
