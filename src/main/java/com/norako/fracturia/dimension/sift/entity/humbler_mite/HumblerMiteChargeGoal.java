package com.norako.fracturia.dimension.sift.entity.humbler_mite;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Fonce sur sa cible et, une fois tout près, se met à gonfler. */
final class HumblerMiteChargeGoal extends Goal {
	/** Un peu plus vite qu'un joueur qui court. */
	private static final double CHARGE_SPEED = 1.48;
	/** Distance, en blocs, à laquelle il se plante devant sa cible. */
	private static final double SWELL_DISTANCE = 2.0;
	private static final int PATH_INTERVAL = 4;

	private final HumblerMite mite;
	private int nextPath;

	HumblerMiteChargeGoal(HumblerMite mite) {
		this.mite = mite;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = mite.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		mite.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		mite.setAggressive(false);
		mite.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = mite.getTarget();
		if (target == null) {
			return;
		}
		mite.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (mite.distanceTo(target) <= SWELL_DISTANCE && mite.hasLineOfSight(target)) {
			mite.getNavigation().stop();
			mite.swell();
		} else if (mite.tickCount >= nextPath) {
			nextPath = mite.tickCount + PATH_INTERVAL;
			mite.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}
}
