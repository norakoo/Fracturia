package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** L'onde sonique du jeu garde ses règles, mais devient un mouvement du combat de Fracturia. */
@Mixin(SonicBoom.class)
abstract class WardenSonicBoomMixin {
	@Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;)Z",
		at = @At("HEAD"), cancellable = true)
	private void fracturia$oneMoveAtATime(ServerLevel level, Warden warden, CallbackInfoReturnable<Boolean> info) {
		if (WardenAction.of(warden) != null) {
			info.setReturnValue(false);
		}
	}

	@Inject(method = "start(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;J)V", at = @At("TAIL"))
	private void fracturia$charge(ServerLevel level, Warden warden, long time, CallbackInfo info) {
		WardenAction.begin(warden, WardenMove.SONIC_BOOM);
	}

	/** Fait croire que le tir est déjà parti : WardenCombat s'en charge, au rythme du rayon. */
	@ModifyExpressionValue(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;J)V",
		at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/world/entity/ai/Brain;hasMemoryValue(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;)Z"))
	private boolean fracturia$noVanillaShot(boolean shot) {
		return true;
	}
}
