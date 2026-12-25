package com.norako.fracturia.dimension.sift.entity.humbler_grub;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Crache de l'acide sur sa cible en restant loin d'elle. Si on l'approche ou si on le frappe, il s'éloigne.
 * Comme il est lent, il se retourne quand même pour cracher quand la fuite a assez duré.
 */
final class HumblerGrubAttackGoal extends Goal {
	private static final double APPROACH_SPEED = 0.8;
	private static final double FLEE_SPEED = 1.1;

	/** Il s'approche jusqu'à la première distance, et ne repart que si la cible dépasse la seconde, qui est la portée du crachat. */
	private static final double KEEP_DISTANCE = 10.0;
	private static final double SPIT_RANGE = 14.0;
	/** Il fuit quand la cible est plus près que la première distance, jusqu'à atteindre la seconde. */
	private static final double DANGER_DISTANCE = 6.0;
	private static final double SAFE_DISTANCE = 12.0;
	private static final int FLEE_TICKS = 60;

	/** Temps entre deux crachats, animation comprise. */
	private static final int SPIT_INTERVAL = 80;
	private static final int FIRST_SPIT = 15;
	private static final int PATH_INTERVAL = 10;

	private final HumblerGrub grub;
	private boolean settled;
	private int nextSpit;
	private int nextPath;
	private int fleeUntil;

	HumblerGrubAttackGoal(HumblerGrub grub) {
		this.grub = grub;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = grub.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		grub.setAggressive(true);
		settled = false;
		nextPath = 0;
		fleeUntil = 0;
		nextSpit = Math.max(nextSpit, grub.tickCount + FIRST_SPIT);
	}

	@Override
	public void stop() {
		grub.setAggressive(false);
		grub.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = grub.getTarget();
		if (target == null) {
			return;
		}
		int now = grub.tickCount;
		double distance = grub.distanceTo(target);
		boolean fleeing = now < fleeUntil && distance < SAFE_DISTANCE;
		if (!fleeing && now >= nextSpit && distance <= SPIT_RANGE && grub.hasLineOfSight(target)) {
			nextSpit = now + SPIT_INTERVAL;
			grub.getNavigation().stop();
			grub.spit(target);
		} else if (fleeing) {
			flee(target);
		} else if (distance < DANGER_DISTANCE || grub.hurtTime > 0) {
			fleeUntil = now + FLEE_TICKS;
			nextPath = now;
			grub.getNavigation().stop();
			flee(target);
		} else {
			keepDistance(target, distance);
		}
	}

	private void flee(LivingEntity target) {
		if (grub.tickCount < nextPath || !grub.getNavigation().isDone()) {
			return;
		}
		nextPath = grub.tickCount + PATH_INTERVAL;
		Vec3 refuge = DefaultRandomPos.getPosAway(grub, 12, 5, target.position());
		if (refuge != null) {
			grub.getNavigation().moveTo(refuge.x, refuge.y, refuge.z, FLEE_SPEED);
		}
	}

	private void keepDistance(LivingEntity target, double distance) {
		grub.getLookControl().setLookAt(target, 30.0F, 30.0F);
		settled = distance <= (settled ? SPIT_RANGE : KEEP_DISTANCE) && grub.hasLineOfSight(target);
		if (settled) {
			grub.getNavigation().stop();
		} else if (grub.tickCount >= nextPath) {
			nextPath = grub.tickCount + PATH_INTERVAL;
			grub.getNavigation().moveTo(target, APPROACH_SPEED);
		}
	}
}
