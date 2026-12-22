package com.norako.fracturia.client.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.registry.FracturiaEffects;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Englué, le joueur a une vitesse nulle : sans ça, Minecraft zoomerait très fort sa vue. */
@Mixin(AbstractClientPlayer.class)
public abstract class WebbedFovMixin {
	@ModifyExpressionValue(method = "getFieldOfViewModifier", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/player/AbstractClientPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double fracturia$keepFieldOfView(double speed) {
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		return player.hasEffect(FracturiaEffects.WEBBED) ? player.getAbilities().getWalkingSpeed() : speed;
	}
}
