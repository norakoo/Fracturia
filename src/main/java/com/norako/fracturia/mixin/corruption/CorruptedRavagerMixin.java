package com.norako.fracturia.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.corruption.Corruption;
import net.minecraft.world.entity.monster.Ravager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Rugissement du ravageur corrompu : ses dégâts sont fixes dans Minecraft, ils ne suivent pas son attribut de dégâts. */
@Mixin(Ravager.class)
public abstract class CorruptedRavagerMixin {
	@ModifyExpressionValue(method = "roar", at = @At(value = "CONSTANT", args = "floatValue=6.0F"))
	private float fracturia$strongerRoar(float damage) {
		return damage * Corruption.damageMultiplier((Ravager) (Object) this);
	}
}
