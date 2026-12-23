package com.norako.fracturia.dimension.sift.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.warden.Warden;

/** La mort du Warden : son cœur s'éteint, il s'effondre, ses âmes s'échappent et le sol le reprend. */
public final class WardenDeath {
	/** Durée de l'animation (5,2 secondes). */
	public static final int DURATION = 104;
	/** Il touche le sol. */
	public static final int FALL = 51;
	/** Il commence à s'enfoncer. */
	public static final int SINK = 70;

	private static final int SOULS = 10;
	private static final int SOUL_INTERVAL = 3;

	private WardenDeath() {
	}

	public static void tick(ServerLevel level, Warden warden, int elapsed) {
		if (elapsed == FALL) {
			warden.playSound(SoundEvents.MACE_SMASH_GROUND, 2.0F, 0.5F);
		} else if (elapsed == SINK) {
			warden.playSound(SoundEvents.WARDEN_DIG, 2.0F, 0.6F);
		}
		int since = elapsed - FALL - 3;
		if (since >= 0 && since % SOUL_INTERVAL == 0 && since / SOUL_INTERVAL < SOULS) {
			double x = warden.getX() + Mth.nextDouble(warden.getRandom(), -0.8, 0.8);
			double z = warden.getZ() + Mth.nextDouble(warden.getRandom(), -0.8, 0.8);
			// Zéro particule : le jeu en envoie une seule, avec cette direction.
			level.sendParticles(ParticleTypes.SCULK_SOUL, x, warden.getY() + 0.6, z, 0, 0.0, 1.0, 0.0, 0.12);
			warden.playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.8F + 0.04F * since);
		}
	}
}
