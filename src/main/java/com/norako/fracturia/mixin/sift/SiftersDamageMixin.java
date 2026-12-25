package com.norako.fracturia.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.SiftersBoost;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Augmente tous les dégâts des Sifters liés à un Sprout ou enragés, y compris ceux de leurs projectiles. */
@Mixin(LivingEntity.class)
public abstract class SiftersDamageMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float fracturia$boostedDamage(float damage, ServerLevel level, DamageSource source) {
		return damage * SiftersBoost.damageMultiplier(source);
	}
}
