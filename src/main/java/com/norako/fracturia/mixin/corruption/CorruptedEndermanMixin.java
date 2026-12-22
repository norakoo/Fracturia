package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** L'eau et la pluie ne blessent plus l'Enderman corrompu. */
@Mixin(Enderman.class)
public abstract class CorruptedEndermanMixin {
	@Inject(method = "isSensitiveToWater", at = @At("HEAD"), cancellable = true)
	private void fracturia$resistWater(CallbackInfoReturnable<Boolean> cir) {
		if (Corruption.hasAbility((Enderman) (Object) this, CorruptionAbility.WATERPROOF)) {
			cir.setReturnValue(false);
		}
	}
}
