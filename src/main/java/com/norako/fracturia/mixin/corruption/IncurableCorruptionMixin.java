package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La corruption est irréversible : une pomme dorée ne soigne pas un zombie villageois corrompu. */
@Mixin(ZombieVillager.class)
public abstract class IncurableCorruptionMixin {
	@Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
	private void fracturia$refuseCure(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (player.getItemInHand(hand).is(Items.GOLDEN_APPLE) && Corruption.isCorrupted((ZombieVillager) (Object) this)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
