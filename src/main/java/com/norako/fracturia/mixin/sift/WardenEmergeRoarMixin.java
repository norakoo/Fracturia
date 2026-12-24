package com.norako.fracturia.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.warden.WardenEmergence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le cri que pousse le Warden une fois sorti du sol. */
@Mixin(Warden.class)
abstract class WardenEmergeRoarMixin {
	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void fracturia$roarOnceOut(ServerLevel level, CallbackInfo info) {
		Warden warden = (Warden) (Object) this;
		if (warden.hasPose(Pose.EMERGING)
			&& warden.getBrain().getTimeUntilExpiry(MemoryModuleType.IS_EMERGING) == WardenEmergence.DURATION - WardenEmergence.ROAR_SOUND) {
			warden.playSound(SoundEvents.WARDEN_ROAR, 3.0F, 1.0F);
		}
	}
}
