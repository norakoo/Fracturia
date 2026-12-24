package com.norako.fracturia.dimension.sift.entity.seedling;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Court après sa cible, puis s'arrête pour la mordre. Les dégâts tombent plus tard, quand la gueule se referme. */
final class SeedlingBiteGoal extends MeleeAttackGoal {
	private static final double RUN_SPEED = 1.3;

	private final Seedling seedling;

	SeedlingBiteGoal(Seedling seedling) {
		super(seedling, RUN_SPEED, true);
		this.seedling = seedling;
	}

	@Override
	protected void checkAndPerformAttack(LivingEntity target) {
		if (canPerformAttack(target)) {
			resetAttackCooldown();
			seedling.bite(target);
		}
	}
}
