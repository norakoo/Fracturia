package com.norako.fracturia.dimension.sift.entity.trapper;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * De loin, enferme sa cible entre des piliers. Le reste du temps, il lui fonce dessus pour la griffer,
 * puis garde ses distances en tournant autour d'elle.
 */
final class TrapperAttackGoal extends Goal {
	private static final double CHARGE_SPEED = 1.6;
	private static final double PROWL_SPEED = 1.25;

	/** Distances de Pillar Summon, en blocs, et temps entre deux, en ticks. */
	private static final double MIN_SUMMON_DISTANCE = 6.0;
	private static final double MAX_SUMMON_DISTANCE = 14.0;
	private static final int SUMMON_INTERVAL = 160;
	/** Il laisse ses piliers faire leur travail avant de foncer. */
	private static final int SUMMON_REST = 45;

	private static final double SWIPE_DISTANCE = 2.5;
	private static final int SWIPE_REST = 60;

	private static final int PATH_INTERVAL = 4;
	/** Quand il garde ses distances, il passe d'un point à l'autre d'un cercle autour de sa cible. */
	private static final int PROWL_INTERVAL = 12;
	private static final double PROWL_DISTANCE = 8.0;
	private static final float PROWL_TURN = 35.0F * Mth.DEG_TO_RAD;

	private final Trapper trapper;
	private int nextPath;
	private int nextSummon;
	private int nextSwipe;
	private int prowlSide = 1;

	TrapperAttackGoal(Trapper trapper) {
		this.trapper = trapper;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = trapper.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		trapper.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		trapper.setAggressive(false);
		trapper.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = trapper.getTarget();
		if (target == null) {
			return;
		}
		trapper.getLookControl().setLookAt(target, 30.0F, 30.0F);
		int now = trapper.tickCount;
		double distance = trapper.distanceTo(target);
		if (now >= nextSummon && distance >= MIN_SUMMON_DISTANCE && distance <= MAX_SUMMON_DISTANCE && trapper.hasLineOfSight(target)) {
			trapper.getNavigation().stop();
			trapper.summonPillars(target);
			nextSummon = now + SUMMON_INTERVAL;
			nextSwipe = Math.max(nextSwipe, now + TrapperAction.SNARE_ATTACK.ticks() + SUMMON_REST);
			nextPath = 0;
		} else if (now < nextSwipe) {
			prowl(target);
		} else if (distance <= SWIPE_DISTANCE && trapper.hasLineOfSight(target)) {
			trapper.getNavigation().stop();
			trapper.swipe(target);
			nextSwipe = now + TrapperAction.SWIPE_ESCAPE.ticks() + SWIPE_REST;
			nextPath = 0;
			prowlSide = trapper.getRandom().nextBoolean() ? 1 : -1;
		} else if (now >= nextPath) {
			nextPath = now + PATH_INTERVAL;
			trapper.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}

	private void prowl(LivingEntity target) {
		if (trapper.tickCount < nextPath) {
			return;
		}
		nextPath = Math.min(trapper.tickCount + PROWL_INTERVAL, nextSwipe);
		double angle = Mth.atan2(trapper.getZ() - target.getZ(), trapper.getX() - target.getX()) + prowlSide * PROWL_TURN;
		double x = target.getX() + Math.cos(angle) * PROWL_DISTANCE;
		double z = target.getZ() + Math.sin(angle) * PROWL_DISTANCE;
		if (!trapper.getNavigation().moveTo(x, target.getY(), z, PROWL_SPEED)) {
			prowlSide = -prowlSide;
		}
	}
}
