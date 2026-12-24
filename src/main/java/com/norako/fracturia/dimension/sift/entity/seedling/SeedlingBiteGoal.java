package com.norako.fracturia.dimension.sift.entity.seedling;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Court après sa cible, la mord, puis reprend son souffle sur place avant de repartir.
 * Les dégâts tombent pendant la morsure, quand la gueule se referme.
 */
final class SeedlingBiteGoal extends MeleeAttackGoal {
	private static final double RUN_SPEED = 1.3;
	/** Pause après une morsure, une fois l'animation finie. */
	private static final int RECOVERY = 30;

	private final Seedling seedling;
	private int recovery;

	SeedlingBiteGoal(Seedling seedling) {
		super(seedling, RUN_SPEED, true);
		this.seedling = seedling;
	}

	@Override
	public void tick() {
		LivingEntity target = seedling.getTarget();
		if (recovery == 0 || target == null) {
			super.tick();
			return;
		}
		recovery--;
		seedling.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (recovery == 0) {
			seedling.getNavigation().moveTo(target, RUN_SPEED);
		}
	}

	@Override
	protected void checkAndPerformAttack(LivingEntity target) {
		if (canPerformAttack(target)) {
			recovery = RECOVERY;
			seedling.getNavigation().stop();
			seedling.bite(target);
		}
	}
}
