package com.norako.fracturia.dimension.sift.entity.humbler_nymph;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Fonce sur sa cible, tourne sur lui-même une fois assez près, puis rôde autour d'elle avant de recommencer. */
final class HumblerNymphAttackGoal extends Goal {
	/** Un peu plus vite qu'un joueur qui court. */
	private static final double CHARGE_SPEED = 1.48;
	private static final double PROWL_SPEED = 0.9;
	/** Distance, en blocs, à laquelle il se met à tourner. */
	private static final double SPIN_DISTANCE = 3.0;
	/** Pause entre la fin d'une attaque et la charge suivante, en ticks. */
	private static final int REST = 40;
	private static final int PATH_INTERVAL = 4;
	/** Pendant sa pause, il passe d'un point à l'autre d'un cercle autour de sa cible. */
	private static final int PROWL_INTERVAL = 12;
	private static final double PROWL_DISTANCE = 4.5;
	private static final float PROWL_TURN = 50.0F * Mth.DEG_TO_RAD;

	private final HumblerNymph nymph;
	private int nextPath;
	private int nextCharge;
	private int prowlSide = 1;

	HumblerNymphAttackGoal(HumblerNymph nymph) {
		this.nymph = nymph;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = nymph.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nymph.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		nymph.setAggressive(false);
		nymph.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = nymph.getTarget();
		if (target == null) {
			return;
		}
		nymph.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (nymph.tickCount < nextCharge) {
			prowl(target);
		} else if (nymph.distanceTo(target) <= SPIN_DISTANCE && nymph.hasLineOfSight(target)) {
			nymph.getNavigation().stop();
			nymph.spin(target);
			nextCharge = nymph.tickCount + HumblerNymphAction.SPIN.ticks() + REST;
			nextPath = 0;
			prowlSide = nymph.getRandom().nextBoolean() ? 1 : -1;
		} else if (nymph.tickCount >= nextPath) {
			nextPath = nymph.tickCount + PATH_INTERVAL;
			nymph.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}

	private void prowl(LivingEntity target) {
		if (nymph.tickCount < nextPath) {
			return;
		}
		nextPath = Math.min(nymph.tickCount + PROWL_INTERVAL, nextCharge);
		double angle = Mth.atan2(nymph.getZ() - target.getZ(), nymph.getX() - target.getX()) + prowlSide * PROWL_TURN;
		double x = target.getX() + Math.cos(angle) * PROWL_DISTANCE;
		double z = target.getZ() + Math.sin(angle) * PROWL_DISTANCE;
		if (!nymph.getNavigation().moveTo(x, target.getY(), z, PROWL_SPEED)) {
			prowlSide = -prowlSide;
		}
	}
}
