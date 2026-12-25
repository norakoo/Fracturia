package com.norako.fracturia.dimension.sift.entity.pollinator;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * S'arrête à bonne distance de sa cible et lui crache des globes. Si on l'approche, il ne recule pas : il frappe avec sa langue.
 */
final class PollinatorAttackGoal extends Goal {
	private static final double RUN_SPEED = 1.0;
	/** Il s'arrête à cette distance, et ne repart que si la cible s'éloigne nettement. */
	private static final double KEEP_DISTANCE = 8.0;
	private static final double LOSE_DISTANCE = 11.0;
	private static final double STRIKE_DISTANCE = 2.5;

	/** Temps entre deux attaques, animation comprise. */
	private static final int SPIT_INTERVAL = 80;
	private static final int STRIKE_INTERVAL = 40;
	private static final int FIRST_SPIT = 15;
	private static final int PATH_INTERVAL = 10;

	private final Pollinator pollinator;
	private boolean settled;
	private int nextSpit;
	private int nextStrike;
	private int nextPath;

	PollinatorAttackGoal(Pollinator pollinator) {
		this.pollinator = pollinator;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = pollinator.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		pollinator.setAggressive(true);
		settled = false;
		nextPath = 0;
		nextSpit = Math.max(nextSpit, pollinator.tickCount + FIRST_SPIT);
	}

	@Override
	public void stop() {
		pollinator.setAggressive(false);
		pollinator.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = pollinator.getTarget();
		if (target == null) {
			return;
		}
		pollinator.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = pollinator.distanceTo(target);
		settled = distance <= (settled ? LOSE_DISTANCE : KEEP_DISTANCE) && pollinator.hasLineOfSight(target);
		if (settled) {
			pollinator.getNavigation().stop();
			attack(target, distance);
		} else if (pollinator.tickCount >= nextPath) {
			nextPath = pollinator.tickCount + PATH_INTERVAL;
			pollinator.getNavigation().moveTo(target, RUN_SPEED);
		}
	}

	private void attack(LivingEntity target, double distance) {
		int now = pollinator.tickCount;
		if (distance <= STRIKE_DISTANCE) {
			if (now >= nextStrike) {
				nextStrike = now + STRIKE_INTERVAL;
				pollinator.strike(target);
			}
		} else if (now >= nextSpit) {
			nextSpit = now + SPIT_INTERVAL;
			pollinator.spit(target);
		}
	}
}
