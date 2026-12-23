package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.client.dimension.sift.entity.SiftWardenAnimations;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.monster.warden.WardenModel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tous les Wardens jouent les animations de Fracturia à la place de celles du jeu. */
@Mixin(WardenModel.class)
abstract class SiftWardenAnimationsMixin {
	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/animation/definitions/WardenAnimation;WARDEN_EMERGE:Lnet/minecraft/client/animation/AnimationDefinition;"))
	private AnimationDefinition fracturia$emerge(AnimationDefinition vanilla) {
		return SiftWardenAnimations.EMERGE;
	}
}
