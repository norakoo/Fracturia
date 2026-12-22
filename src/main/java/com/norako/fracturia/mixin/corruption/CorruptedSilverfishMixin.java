package com.norako.fracturia.mixin.corruption;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.corruption.Corruption;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Un silverfish corrompu ne se cache plus dans la pierre : il en ressortirait normal, or la corruption est irréversible. */
@Mixin(targets = "net.minecraft.world.entity.monster.Silverfish$SilverfishMergeWithStoneGoal")
public abstract class CorruptedSilverfishMixin extends RandomStrollGoal {
	protected CorruptedSilverfishMixin(PathfinderMob mob, double speed) {
		super(mob, speed);
	}

	@ModifyExpressionValue(method = "canUse", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/InfestedBlock;isCompatibleHostBlock(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean fracturia$neverHide(boolean compatible) {
		return compatible && !Corruption.isCorrupted(this.mob);
	}
}
