package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.hunter.SoulBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur pris dans la chaîne d'un Hunter ne peut ni marcher, ni sauter. */
@Mixin(KeyboardInput.class)
abstract class SoulBoundInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$bound(CallbackInfo info) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && SoulBinding.isBound(player)) {
			keyPresses = Input.EMPTY;
			moveVector = Vec2.ZERO;
		}
	}
}
