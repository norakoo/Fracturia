package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** « Zombie » devient « Zombie Corrompu ». Un nom donné avec une étiquette reste prioritaire. */
@Mixin(Entity.class)
public abstract class CorruptedNameMixin {
	@Inject(method = "getTypeName", at = @At("RETURN"), cancellable = true)
	private void fracturia$corruptedName(CallbackInfoReturnable<Component> cir) {
		if (Corruption.isCorrupted((Entity) (Object) this)) {
			cir.setReturnValue(Component.translatable("entity.fracturia.corrupted", cir.getReturnValue()));
		}
	}
}
