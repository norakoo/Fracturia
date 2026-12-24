package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.behavior.warden.Sniffing;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Le reniflement du jeu part d'un bloc : WardenSounds en joue un pour chaque mouvement de tête. */
@Mixin(Sniffing.class)
abstract class WardenSniffingMixin {
	@WrapWithCondition(method = "start(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;J)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/warden/Warden;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private boolean fracturia$noVanillaSniff(Warden warden, SoundEvent sound, float volume, float pitch) {
		return false;
	}
}
