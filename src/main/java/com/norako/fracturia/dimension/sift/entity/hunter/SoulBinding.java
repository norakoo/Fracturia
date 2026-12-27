package com.norako.fracturia.dimension.sift.entity.hunter;

import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Le sort qui lie une proie prise dans la chaîne d'un Hunter. Un joueur lié ne peut plus marcher ni sauter,
 * mais il regarde où il veut et se sert de ses mains.
 */
public final class SoulBinding {
	/** Le sort s'use tout seul, au cas où le Hunter disparaîtrait sans relâcher sa proie. */
	private static final int LIFE = 60;

	private SoulBinding() {
	}

	static void bind(LivingEntity prey) {
		prey.stopRiding();
		prey.stopFallFlying();
		prey.setSprinting(false);
		prey.setAttached(FracturiaAttachments.SOUL_BOUND_UNTIL, prey.level().getGameTime() + LIFE);
		drag(prey, Vec3.ZERO);
	}

	static void release(LivingEntity prey) {
		prey.removeAttached(FracturiaAttachments.SOUL_BOUND_UNTIL);
	}

	/** Emmène la proie à cette vitesse, en blocs par tick, quoi qu'elle fasse. */
	static void drag(LivingEntity prey, Vec3 speed) {
		prey.setDeltaMovement(speed);
		prey.syncVelocity = true;
		prey.resetFallDistance();
		if (prey instanceof Mob mob) {
			mob.getNavigation().stop();
		}
	}

	public static boolean isBound(LivingEntity entity) {
		Long until = entity.getAttached(FracturiaAttachments.SOUL_BOUND_UNTIL);
		return until != null && entity.isAlive() && entity.level().getGameTime() < until;
	}
}
