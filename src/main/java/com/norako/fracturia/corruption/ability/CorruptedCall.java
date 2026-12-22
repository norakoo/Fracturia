package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Cri d'une créature corrompue : une fois par combat, elle envoie les corrompus proches sur sa cible.
 * Ceux qui ont entendu un cri ne crient pas à leur tour, pour qu'une ancienne cité entière n'arrive pas.
 */
public final class CorruptedCall {
	private static final double RADIUS = 24.0;
	/** Le combat est fini après ce temps sans cible (30 secondes) : elle pourra crier de nouveau. */
	private static final int COOLDOWN = 600;
	private static final int CHECK_INTERVAL = 10;

	private CorruptedCall() {
	}

	/** Appelé à chaque tick côté serveur. */
	public static void tick(ServerLevel level, Mob mob) {
		if (mob.tickCount % CHECK_INTERVAL != 0) {
			return;
		}
		LivingEntity target = mob.getTarget();
		if (target == null || !Corruption.hasAbility(mob, CorruptionAbility.CALL)) {
			return;
		}
		boolean silent = mob.getAttachedOrElse(FracturiaAttachments.CALL_COOLDOWN, 0L) > level.getGameTime();
		startCooldown(level, mob);
		if (!silent) {
			call(level, mob, target);
		}
	}

	private static void call(ServerLevel level, Mob caller, LivingEntity target) {
		level.playSound(null, caller.getX(), caller.getEyeY(), caller.getZ(),
			SoundEvents.SCULK_SHRIEKER_SHRIEK, caller.getSoundSource(), 2.0f, 0.8f);
		for (int delay = 0; delay < 3; delay++) {
			level.sendParticles(new ShriekParticleOption(delay * 5), caller.getX(), caller.getEyeY(), caller.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		}
		for (Mob other : level.getEntitiesOfClass(Mob.class, caller.getBoundingBox().inflate(RADIUS),
				other -> other != caller && other.isAlive() && Corruption.isCorrupted(other))) {
			startCooldown(level, other);
			if (other.getTarget() == null && other.canAttack(target)) {
				other.setTarget(target);
			}
		}
	}

	private static void startCooldown(ServerLevel level, Mob mob) {
		mob.setAttached(FracturiaAttachments.CALL_COOLDOWN, level.getGameTime() + COOLDOWN);
	}
}
