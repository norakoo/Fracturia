package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.revival.CorruptionRevival;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Une créature enveloppée par le Sculk ne bouge pas et n'attaque pas. */
@Mixin(LivingEntity.class)
public abstract class RevivalImmobileMixin {
	@Inject(method = "isImmobile", at = @At("RETURN"), cancellable = true)
	private void fracturia$stayDown(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && CorruptionRevival.isReviving((LivingEntity) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
