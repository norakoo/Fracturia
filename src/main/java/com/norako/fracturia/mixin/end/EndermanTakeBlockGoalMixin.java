package com.norako.fracturia.mixin.end;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanCombat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le jeu fait disparaître le bloc tout de suite : ici, l'Enderman prend le temps de se baisser et de l'arracher. */
@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanTakeBlockGoal")
abstract class EndermanTakeBlockGoalMixin {
	@Shadow
	@Final
	private Enderman enderman;

	/** Il se baisse jusqu'à ses pieds : il ne choisit que des blocs posés à sa hauteur (le jeu cherche jusqu'à 2 blocs plus haut). */
	@ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "doubleValue=3.0"))
	private double fracturia$onlyAtItsFeet(double height) {
		return 1.0;
	}

	@Inject(method = "tick", cancellable = true,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
	private void fracturia$bendDown(CallbackInfo info, @Local BlockPos pos) {
		EndermanCombat.grab(enderman, pos);
		info.cancel();
	}
}
