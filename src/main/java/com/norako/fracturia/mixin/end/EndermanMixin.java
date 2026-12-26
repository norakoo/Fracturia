package com.norako.fracturia.mixin.end;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanAction;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanCombat;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanSounds;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanTeleport;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Branche les mouvements de Fracturia sur tous les Endermans. */
@Mixin(Enderman.class)
abstract class EndermanMixin extends Monster {
	/** Durée de l'animation de mort (2,8 secondes). */
	@Unique
	private static final int FRACTURIA$DEATH = 56;

	@Unique
	private final EndermanCombat fracturia$combat = new EndermanCombat((Enderman) (Object) this);

	private EndermanMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			fracturia$combat.tick(level, super::doHurtTarget);
		}
	}

	/** Le coup du jeu blesse tout de suite : celui-ci commence un mouvement, qui blessera à l'impact. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		return fracturia$combat.attack(target);
	}

	@WrapMethod(method = "hurtServer")
	private boolean fracturia$interrupt(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
		fracturia$combat.letGo();
		boolean hurt = original.call(level, source, damage);
		if (hurt) {
			fracturia$combat.onHurt(level);
		}
		return hurt;
	}

	@WrapMethod(method = "teleport(DDD)Z")
	private boolean fracturia$rememberTeleport(double x, double y, double z, Operation<Boolean> original) {
		Vec3 from = position();
		boolean moved = original.call(x, y, z);
		if (moved) {
			EndermanAction.end((Enderman) (Object) this);
			EndermanTeleport.record((Enderman) (Object) this, from);
			EndermanSounds.vanish((Enderman) (Object) this, from);
		}
		return moved;
	}

	/** Les deux sons du jeu, au départ et à l'arrivée : les nôtres les remplacent. */
	@WrapWithCondition(method = "teleport(DDD)Z", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
	private boolean fracturia$quietDeparture(Level level, Entity except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
		return false;
	}

	@WrapWithCondition(method = "teleport(DDD)Z", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/monster/Enderman;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private boolean fracturia$quietArrival(Enderman enderman, SoundEvent sound, float volume, float pitch) {
		return false;
	}

	/** Une voix plus grave, pour ses grognements, sa douleur et sa mort. */
	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.8F;
	}

	/** Un second cri, encore plus grave, sous le premier. */
	@Override
	protected void playHurtSound(DamageSource source) {
		super.playHurtSound(source);
		playSound(SoundEvents.ENDERMAN_HURT, 0.5F, getVoicePitch() * 0.8F);
	}

	/** Calme, il grogne tout bas. Ses gestes ont leurs propres sons : aucun grognement au hasard par-dessus. */
	@Override
	public void playAmbientSound() {
		Enderman enderman = (Enderman) (Object) this;
		if (EndermanAction.of(enderman) == null) {
			playSound(getAmbientSound(), enderman.isCreepy() ? 1.0F : 0.6F, getVoicePitch());
		}
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || EndermanAction.isHelpless((Enderman) (Object) this);
	}

	/** Laisse à l'animation de mort le temps de finir. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (deathTime >= FRACTURIA$DEATH && level() instanceof ServerLevel level && !isRemoved()) {
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.6), getZ(), 60, 0.1, 0.9, 0.1, 0.06);
			remove(RemovalReason.KILLED);
		}
	}
}
