package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** « Zombie » devient « Zombie Corrompu », « Sorcière » devient « Sorcière Corrompue ». Un nom donné avec une étiquette reste prioritaire. */
@Mixin(Entity.class)
public abstract class CorruptedNameMixin {
	@Inject(method = "getTypeName", at = @At("RETURN"), cancellable = true)
	private void fracturia$corruptedName(CallbackInfoReturnable<Component> cir) {
		Entity entity = (Entity) (Object) this;
		if (Corruption.isCorrupted(entity)) {
			Corruption.variantOf(entity.level(), entity.getType())
				.ifPresent(variant -> cir.setReturnValue(Component.translatable(variant.name(), cir.getReturnValue())));
		}
	}
}
