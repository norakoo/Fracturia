package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur projeté au sol ne peut ni marcher, ni sauter. */
@Mixin(KeyboardInput.class)
abstract class KnockdownInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$stunned(CallbackInfo info) {
		if (KnockdownView.isLocalPlayerDown()) {
			keyPresses = Input.EMPTY;
			moveVector = Vec2.ZERO;
		}
	}
}
