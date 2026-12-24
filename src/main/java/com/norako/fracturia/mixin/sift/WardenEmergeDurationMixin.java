package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.dimension.sift.entity.warden.WardenEmergence;
import net.minecraft.world.entity.monster.warden.WardenAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Laisse au Warden le temps de finir son cri avant d'attaquer. */
@Mixin(WardenAi.class)
abstract class WardenEmergeDurationMixin {
	@ModifyExpressionValue(method = "<clinit>",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I", ordinal = 0),
		slice = @Slice(from = @At(value = "CONSTANT", args = "floatValue=133.59999")))
	private static int fracturia$emergeDuration(int vanilla) {
		return WardenEmergence.DURATION;
	}
}
