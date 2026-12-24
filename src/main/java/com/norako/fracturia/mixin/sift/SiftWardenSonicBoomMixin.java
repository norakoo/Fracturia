package com.norako.fracturia.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.warden.SiftWarden;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Affaiblit l'attaque sonique des Wardens du rituel. */
@Mixin(LivingEntity.class)
public abstract class SiftWardenSonicBoomMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float fracturia$weakerSonicBoom(float damage, ServerLevel level, DamageSource source) {
		return source.is(DamageTypes.SONIC_BOOM) && source.getEntity() instanceof SiftWarden
			? damage * SiftWarden.SONIC_BOOM_MULTIPLIER
			: damage;
	}
}
