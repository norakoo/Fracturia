package com.norako.fracturia.dimension.sift.entity.stalker;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Il court sur sa cible, fonce sur elle quand elle est loin et enchaîne ses coups quand il est collé à elle. */
final class StalkerAttackGoal extends Goal {
	private static final double CHARGE_SPEED = 1.7;
	private static final double PROWL_SPEED = 1.4;

	private static final double COMBO_DISTANCE = 3.0;
	private static final double COMBO_HEIGHT = 1.5;
	private static final int COMBO_REST = 60;

	/** Distances du Dash, en blocs, et temps entre deux, en ticks. */
	private static final double MIN_DASH_DISTANCE = 5.0;
	private static final double MAX_DASH_DISTANCE = 12.0;
	private static final double DASH_HEIGHT = 2.0;
	private static final int DASH_INTERVAL = 120;

	private static final int PATH_INTERVAL = 4;
	/** Entre deux combos, il tourne autour de sa cible, d'un point à l'autre d'un cercle. */
	private static final int PROWL_INTERVAL = 10;
	private static final double PROWL_DISTANCE = 5.5;
	private static final float PROWL_TURN = 50.0F * Mth.DEG_TO_RAD;

	private final Stalker stalker;
	private int nextPath;
	private int nextCombo;
	private int nextDash;
	private int prowlSide = 1;

	StalkerAttackGoal(Stalker stalker) {
		this.stalker = stalker;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = stalker.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		stalker.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		stalker.setAggressive(false);
		stalker.getNavigation().stop();
	}

	/** N'est pas appelé pendant ses actions : il ne reprend la main qu'une fois son attaque finie. */
	@Override
	public void tick() {
		LivingEntity target = stalker.getTarget();
		if (target == null) {
			return;
		}
		stalker.getLookControl().setLookAt(target, 30.0F, 30.0F);
		int now = stalker.tickCount;
		double distance = stalker.distanceTo(target);
		if (stalker.onGround() && stalker.hasLineOfSight(target) && attack(target, now, distance)) {
			nextPath = 0;
			prowlSide = stalker.getRandom().nextBoolean() ? 1 : -1;
		} else if (now < nextCombo && distance <= PROWL_DISTANCE + 1.0) {
			prowl(target);
		} else if (now >= nextPath) {
			nextPath = now + PATH_INTERVAL;
			stalker.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}

	private boolean attack(LivingEntity target, int now, double distance) {
		double height = Math.abs(target.getY() - stalker.getY());
		if (now >= nextCombo && distance <= COMBO_DISTANCE && height <= COMBO_HEIGHT) {
			stalker.combo(target);
			nextCombo = now + StalkerAction.COMBO.ticks() + COMBO_REST;
			return true;
		}
		if (now >= nextDash && distance >= MIN_DASH_DISTANCE && distance <= MAX_DASH_DISTANCE && height <= DASH_HEIGHT) {
			stalker.dash(target);
			nextDash = now + DASH_INTERVAL;
			return true;
		}
		return false;
	}

	private void prowl(LivingEntity target) {
		if (stalker.tickCount < nextPath) {
			return;
		}
		nextPath = Math.min(stalker.tickCount + PROWL_INTERVAL, nextCombo);
		double angle = Mth.atan2(stalker.getZ() - target.getZ(), stalker.getX() - target.getX()) + prowlSide * PROWL_TURN;
		double x = target.getX() + Math.cos(angle) * PROWL_DISTANCE;
		double z = target.getZ() + Math.sin(angle) * PROWL_DISTANCE;
		if (!stalker.getNavigation().moveTo(x, target.getY(), z, PROWL_SPEED)) {
			prowlSide = -prowlSide;
		}
	}
}
