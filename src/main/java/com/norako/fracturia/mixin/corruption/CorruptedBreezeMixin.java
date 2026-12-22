package com.norako.fracturia.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.ability.StrongGust;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Les bourrasques du breeze corrompu repoussent plus fort, dans la même proportion que ses dégâts. */
@Mixin(BreezeWindCharge.class)
public abstract class CorruptedBreezeMixin {
	@ModifyExpressionValue(method = "explode", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
		target = "Lnet/minecraft/world/entity/projectile/hurtingprojectile/windcharge/BreezeWindCharge;EXPLOSION_DAMAGE_CALCULATOR:Lnet/minecraft/world/level/ExplosionDamageCalculator;"))
	private ExplosionDamageCalculator fracturia$strongerGust(ExplosionDamageCalculator calculator) {
		return ((BreezeWindCharge) (Object) this).getOwner() instanceof Mob owner && Corruption.isCorrupted(owner)
			? new StrongGust(Corruption.damageMultiplier(owner)) : calculator;
	}
}
