package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.norako.fracturia.registry.FracturiaDimensions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Le jeu noircit l'horizon des joueurs proches du bas du monde. Au fond d'un gouffre du Sift,
 * c'est la brume qui doit prendre le relais, pas le noir.
 */
@Mixin(FogRenderer.class)
abstract class SiftVoidDarknessMixin {
	@ModifyExpressionValue(method = "computeFogColor",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;voidDarknessOnsetRange()F"))
	private float fracturia$keepMistLit(float range, @Local(argsOnly = true) ClientLevel level) {
		return level.dimension() == FracturiaDimensions.THE_SIFT ? 1.0F : range;
	}
}
