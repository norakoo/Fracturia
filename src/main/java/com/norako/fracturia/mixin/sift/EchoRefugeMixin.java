package com.norako.fracturia.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoRefuge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Les créatures hostiles ne peuvent pas viser quelqu'un qui est à l'abri près d'un Echo Golem. */
@Mixin(Mob.class)
abstract class EchoRefugeMixin {
	@Inject(method = "canAttack", at = @At("RETURN"), cancellable = true)
	private void fracturia$respectRefuge(LivingEntity target, CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValue() && EchoRefuge.protects((Mob) (Object) this, target)) {
			info.setReturnValue(false);
		}
	}
}
