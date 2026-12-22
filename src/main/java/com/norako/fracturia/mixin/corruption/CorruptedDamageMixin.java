package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Double aussi les dégâts à distance des créatures corrompues. */
@Mixin(LivingEntity.class)
public abstract class CorruptedDamageMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float fracturia$corruptedDamage(float damage, ServerLevel level, DamageSource source) {
		return damage * Corruption.rangedDamageMultiplier(source);
	}
}
