package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Un joueur projeté au sol ne peut ni frapper, ni casser de bloc, ni utiliser ce qu'il tient. */
@Mixin(Minecraft.class)
abstract class KnockdownActionsMixin {
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void fracturia$cannotAttack(CallbackInfoReturnable<Boolean> info) {
		if (KnockdownView.isLocalPlayerDown()) {
			info.setReturnValue(false);
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void fracturia$cannotUse(CallbackInfo info) {
		if (KnockdownView.isLocalPlayerDown()) {
			info.cancel();
		}
	}

	/** Le bouton maintenu compte comme relâché : le bloc qu'il cassait se referme. */
	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean fracturia$cannotMine(boolean down) {
		return down && !KnockdownView.isLocalPlayerDown();
	}
}
