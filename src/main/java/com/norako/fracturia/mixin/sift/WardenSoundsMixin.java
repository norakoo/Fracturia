package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import com.norako.fracturia.dimension.sift.entity.warden.WardenSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Joue les sons du Warden au rythme de ses animations, et fait taire ceux du jeu qui tomberaient à côté. */
@Mixin(Warden.class)
abstract class WardenSoundsMixin extends Monster {
	/** Un pied touche le sol toutes les 4 unités de {@code walkAnimation}, soit une fois par bloc. */
	@Unique
	private static final float FRACTURIA$STEP = 4.0F;

	@Unique
	private Pose fracturia$lastPose = Pose.STANDING;
	@Unique
	private int fracturia$poseTicks;
	@Unique
	private int fracturia$steps;

	private WardenSoundsMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$playSounds(CallbackInfo info) {
		Warden warden = (Warden) (Object) this;
		if (level().isClientSide()) {
			int steps = Mth.floor(walkAnimation.position() / FRACTURIA$STEP);
			if (steps != fracturia$steps && walkAnimation.speed() > 0.1F && onGround() && isAlive() && !isSilent()) {
				WardenSounds.step(warden);
			}
			fracturia$steps = steps;
			return;
		}
		fracturia$poseTicks = getPose() == fracturia$lastPose ? fracturia$poseTicks + 1 : 0;
		fracturia$lastPose = getPose();
		WardenSounds.tick(warden, fracturia$poseTicks);
	}

	/** Le pas du jeu ne suit pas l'animation de marche : celui de {@link WardenSounds#step} le remplace. */
	@Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
	private void fracturia$noVanillaStep(BlockPos pos, BlockState state, CallbackInfo info) {
		info.cancel();
	}

	/** Pas de grognement au hasard au milieu d'un mouvement. */
	@ModifyReturnValue(method = "getAmbientSound", at = @At("RETURN"))
	private @Nullable SoundEvent fracturia$focused(@Nullable SoundEvent sound) {
		return WardenAction.of((Warden) (Object) this) == null ? sound : null;
	}

	/** Pendant l'onde sonique, l'étourdissement et la mort, son cœur bat au rythme de l'animation. */
	@WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
	private boolean fracturia$usualHeartbeat(Level level, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean delayed) {
		WardenAction action = WardenAction.of((Warden) (Object) this);
		return isAlive() && (action == null || action.move() != WardenMove.SONIC_BOOM && action.move() != WardenMove.STUN);
	}
}
