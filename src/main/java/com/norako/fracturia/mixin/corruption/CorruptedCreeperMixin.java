package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.ability.SculkBlast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Explosion du creeper corrompu : voir {@link SculkBlast}. */
@Mixin(Creeper.class)
public abstract class CorruptedCreeperMixin {
	private static final String EXPLODE = "Lnet/minecraft/server/level/ServerLevel;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)V";

	@Shadow
	private int explosionRadius;

	@ModifyArg(method = "explodeCreeper", at = @At(value = "INVOKE", target = EXPLODE), index = 4)
	private float fracturia$strongerBlast(float power) {
		return SculkBlast.power((Creeper) (Object) this, power);
	}

	@Inject(method = "explodeCreeper", at = @At(value = "INVOKE", target = EXPLODE, shift = At.Shift.AFTER))
	private void fracturia$spreadSculk(CallbackInfo ci) {
		Creeper creeper = (Creeper) (Object) this;
		if (creeper.level() instanceof ServerLevel level) {
			SculkBlast.spread(level, creeper, SculkBlast.power(creeper, this.explosionRadius * (creeper.isPowered() ? 2.0f : 1.0f)));
		}
	}
}
