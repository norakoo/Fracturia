package com.norako.fracturia.dimension.sift.entity.sentinel;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Galope jusqu'à voir sa cible à portée, lâche un barrage de darts, puis la surveille sur place avant de recommencer. */
final class SentinelBarrageGoal extends Goal {
	private static final double RUN_SPEED = 1.45;
	private static final double RANGE = 12.0;
	/** Pause après un barrage, une fois l'animation finie. */
	private static final int REST = 80;
	private static final int PATH_INTERVAL = 5;

	private final Sentinel sentinel;
	private int restUntil;
	private int nextPath;

	SentinelBarrageGoal(Sentinel sentinel) {
		this.sentinel = sentinel;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = sentinel.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		sentinel.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		sentinel.setAggressive(false);
		sentinel.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = sentinel.getTarget();
		if (target == null) {
			return;
		}
		sentinel.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (sentinel.tickCount < restUntil) {
			sentinel.getNavigation().stop();
		} else if (sentinel.distanceTo(target) <= RANGE && sentinel.hasLineOfSight(target)) {
			sentinel.getNavigation().stop();
			sentinel.barrage(target);
			restUntil = sentinel.tickCount + SentinelAction.BARRAGE.ticks() + REST;
			nextPath = 0;
		} else if (sentinel.tickCount >= nextPath) {
			nextPath = sentinel.tickCount + PATH_INTERVAL;
			sentinel.getNavigation().moveTo(target, RUN_SPEED);
		}
	}
}
