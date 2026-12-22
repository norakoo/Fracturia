package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Les créatures corrompues ont une voix plus grave. */
@Mixin(LivingEntity.class)
public abstract class CorruptedVoiceMixin {
	@Unique
	private static final float FRACTURIA$PITCH = 0.7f;

	@Inject(method = "getVoicePitch", at = @At("RETURN"), cancellable = true)
	private void fracturia$deepVoice(CallbackInfoReturnable<Float> cir) {
		if (Corruption.isCorrupted((LivingEntity) (Object) this)) {
			cir.setReturnValue(cir.getReturnValueF() * FRACTURIA$PITCH);
		}
	}
}
