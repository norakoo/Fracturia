package com.norako.fracturia.dimension.sift.entity.hunter;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Il court sur sa cible, lance sa chaîne quand elle est loin et bondit dès qu'elle est à portée. Collé à elle, il lance son onde. */
final class HunterAttackGoal extends Goal {
	private static final double CHARGE_SPEED = 1.59;
	private static final double PROWL_SPEED = 1.3;

	/** Distances de la chaîne, en blocs, et temps entre deux, en ticks. */
	private static final double MIN_LASSO_DISTANCE = 6.0;
	private static final double MAX_LASSO_DISTANCE = 14.0;
	private static final int LASSO_INTERVAL = 180;

	private static final double STOMP_DISTANCE = 3.0;
	private static final int STOMP_INTERVAL = 200;
	/** Il laisse un peu de temps entre son onde et un bond. */
	private static final int STOMP_REST = 20;

	private static final double POUNCE_DISTANCE = 5.0;
	/** Son bond ne monte ni ne descend de plus que ça. */
	private static final double POUNCE_HEIGHT = 2.5;
	private static final int POUNCE_REST = 60;

	private static final int PATH_INTERVAL = 4;
	/** Entre deux attaques, il tourne autour de sa cible, d'un point à l'autre d'un cercle. */
	private static final int PROWL_INTERVAL = 12;
	private static final double PROWL_DISTANCE = 5.0;
	private static final float PROWL_TURN = 45.0F * Mth.DEG_TO_RAD;

	private final Hunter hunter;
	private int nextPath;
	private int nextLasso;
	private int nextStomp;
	private int nextPounce;
	private int prowlSide = 1;

	HunterAttackGoal(Hunter hunter) {
		this.hunter = hunter;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = hunter.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		hunter.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		hunter.setAggressive(false);
		hunter.getNavigation().stop();
	}

	/** N'est pas appelé pendant ses actions : il ne reprend la main qu'une fois son attaque finie. */
	@Override
	public void tick() {
		LivingEntity target = hunter.getTarget();
		if (target == null) {
			return;
		}
		hunter.getLookControl().setLookAt(target, 30.0F, 30.0F);
		int now = hunter.tickCount;
		double distance = hunter.distanceTo(target);
		nextPounce = Math.max(nextPounce, hunter.lastPounce() + HunterAction.POUNCE.ticks() + POUNCE_REST);
		if (hunter.onGround() && hunter.hasLineOfSight(target) && attack(target, now, distance)) {
			nextPath = 0;
			prowlSide = hunter.getRandom().nextBoolean() ? 1 : -1;
		} else if (now < nextPounce && distance <= PROWL_DISTANCE + 1.0) {
			prowl(target);
		} else if (now >= nextPath) {
			nextPath = now + PATH_INTERVAL;
			hunter.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}

	private boolean attack(LivingEntity target, int now, double distance) {
		if (now >= nextStomp && distance <= STOMP_DISTANCE) {
			hunter.stomp(target);
			nextStomp = now + STOMP_INTERVAL;
			nextPounce = Math.max(nextPounce, now + HunterAction.SOUL_STOMP.ticks() + STOMP_REST);
			return true;
		}
		if (now >= nextPounce && distance <= POUNCE_DISTANCE && Math.abs(target.getY() - hunter.getY()) <= POUNCE_HEIGHT) {
			hunter.pounce(target);
			return true;
		}
		if (now >= nextLasso && distance >= MIN_LASSO_DISTANCE && distance <= MAX_LASSO_DISTANCE) {
			hunter.throwChain(target);
			nextLasso = now + LASSO_INTERVAL;
			return true;
		}
		return false;
	}

	private void prowl(LivingEntity target) {
		if (hunter.tickCount < nextPath) {
			return;
		}
		nextPath = Math.min(hunter.tickCount + PROWL_INTERVAL, nextPounce);
		double angle = Mth.atan2(hunter.getZ() - target.getZ(), hunter.getX() - target.getX()) + prowlSide * PROWL_TURN;
		double x = target.getX() + Math.cos(angle) * PROWL_DISTANCE;
		double z = target.getZ() + Math.sin(angle) * PROWL_DISTANCE;
		if (!hunter.getNavigation().moveTo(x, target.getY(), z, PROWL_SPEED)) {
			prowlSide = -prowlSide;
		}
	}
}
