package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Le jeu compte les monstres pour limiter leur nombre : une partie des Sifteurs n'est pas comptée, il en vit donc davantage. */
@Mixin(NaturalSpawner.class)
abstract class SiftersCapMixin {
	@WrapOperation(method = "createState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;requiresCustomPersistence()Z"))
	private static boolean fracturia$leaveRoom(Mob mob, Operation<Boolean> original) {
		return original.call(mob) || SiftersSpawning.isExtra(mob);
	}
}
