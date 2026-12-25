package com.norako.fracturia.dimension.sift.entity.sprout;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Seul, ou quand il a choisi de fouetter plutôt que d'aider : il fonce sur sa cible en volant et la frappe. */
final class SproutWhipGoal extends Goal {
	private static final double CHARGE_SPEED = 2.2;
	private static final double START_DISTANCE = 4.0;
	/** Pause après un coup, une fois l'animation finie. */
	private static final int REST = 40;
	private static final int PATH_INTERVAL = 5;

	private final Sprout sprout;
	private int restUntil;
	private int nextPath;

	SproutWhipGoal(Sprout sprout) {
		this.sprout = sprout;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = sprout.getTarget();
		return target != null && target.isAlive() && (sprout.wantsToWhip() || sprout.findAlly() == null);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		sprout.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		sprout.setAggressive(false);
		sprout.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = sprout.getTarget();
		if (target == null) {
			return;
		}
		sprout.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (sprout.tickCount < restUntil) {
			sprout.getNavigation().stop();
		} else if (sprout.distanceTo(target) <= START_DISTANCE && sprout.hasLineOfSight(target)) {
			sprout.getNavigation().stop();
			sprout.whip(target);
			restUntil = sprout.tickCount + SproutAction.WHIP.ticks() + REST;
		} else if (sprout.tickCount >= nextPath) {
			nextPath = sprout.tickCount + PATH_INTERVAL;
			sprout.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}
}
