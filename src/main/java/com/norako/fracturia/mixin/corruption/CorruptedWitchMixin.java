package com.norako.fracturia.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.corruption.ability.DarkPotions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Potions de la sorcière corrompue ; celles qu'elle lance pour soigner les pillards ne changent pas. */
@Mixin(Witch.class)
public abstract class CorruptedWitchMixin {
	@ModifyExpressionValue(method = "performRangedAttack", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/alchemy/PotionContents;createItemStack(Lnet/minecraft/world/item/Item;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack fracturia$darkPotion(ItemStack potion, LivingEntity target, float power) {
		return target instanceof Raider ? potion : DarkPotions.darken((Witch) (Object) this, potion);
	}
}
