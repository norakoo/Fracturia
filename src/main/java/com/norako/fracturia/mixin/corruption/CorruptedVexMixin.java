package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un évocateur corrompu invoque des vex corrompus. */
@Mixin(Vex.class)
public abstract class CorruptedVexMixin {
	@Inject(method = "setOwner", at = @At("TAIL"))
	private void fracturia$inheritCorruption(Mob owner, CallbackInfo ci) {
		if (Corruption.isCorrupted(owner)) {
			Corruption.corrupt((Vex) (Object) this);
		}
	}
}
