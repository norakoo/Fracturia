package com.norako.fracturia.dimension.sift.entity.nester;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Galope vers sa cible, l'attaque une seule fois, puis rôde autour d'elle le temps de reprendre son souffle. */
final class NesterHuntGoal extends Goal {
	private static final double CHARGE_SPEED = 1.45;
	private static final double PROWL_SPEED = 1.0;

	/** À cette distance, il commence à claquer des dents. */
	private static final double CHOMP_DISTANCE = 10.0;
	private static final double LUNGE_MAX = 6.5;
	private static final double LUNGE_MIN = 2.5;
	/** Il ne bondit pas sur une cible perchée plus haut, ou plus bas, que ça. */
	private static final double LUNGE_HEIGHT = 1.5;
	private static final double BITE_DISTANCE = 2.2;

	/** Pause après une attaque, une fois l'animation finie, dont une dernière partie sur place, face à la cible. */
	private static final int REST = 60;
	private static final int STARE = 20;
	private static final double PROWL_RADIUS = 5.5;
	/** Angle parcouru autour de la cible entre deux chemins, en degrés. */
	private static final float PROWL_ARC = 55.0F;
	private static final int PATH_INTERVAL = 5;
	private static final int PROWL_INTERVAL = 15;

	private final Nester nester;
	private int restUntil;
	private int nextPath;
	private boolean clockwise;

	NesterHuntGoal(Nester nester) {
		this.nester = nester;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = nester.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nester.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		nester.setAggressive(false);
		nester.setGait(NesterGait.CALM);
		nester.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = nester.getTarget();
		if (target == null) {
			return;
		}
		int rest = restUntil - nester.tickCount;
		if (rest > 0) {
			prowl(target, rest);
		} else {
			charge(target);
		}
	}

	private void charge(LivingEntity target) {
		double distance = nester.distanceTo(target);
		nester.setGait(distance <= CHOMP_DISTANCE ? NesterGait.CHOMP : NesterGait.CHARGE);
		nester.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (attack(target, distance)) {
			nester.getNavigation().stop();
			restUntil = nester.tickCount + nester.action().ticks() + REST;
			clockwise = nester.getRandom().nextBoolean();
			nextPath = 0;
		} else if (nester.tickCount >= nextPath) {
			nextPath = nester.tickCount + PATH_INTERVAL;
			nester.getNavigation().moveTo(target, CHARGE_SPEED);
		}
	}

	private boolean attack(LivingEntity target, double distance) {
		if (!nester.hasLineOfSight(target)) {
			return false;
		}
		if (distance <= BITE_DISTANCE) {
			nester.bite(target);
			return true;
		}
		boolean level = Math.abs(target.getY() - nester.getY()) <= LUNGE_HEIGHT;
		if (distance >= LUNGE_MIN && distance <= LUNGE_MAX && level && nester.onGround()) {
			nester.lunge(target);
			return true;
		}
		return false;
	}

	/** Il tourne autour de sa cible, puis s'arrête et la fixe juste avant de repartir. */
	private void prowl(LivingEntity target, int rest) {
		nester.setGait(NesterGait.PROWL);
		if (rest <= STARE) {
			nester.getNavigation().stop();
			nester.getLookControl().setLookAt(target, 30.0F, 30.0F);
		} else if (nester.tickCount >= nextPath) {
			nextPath = nester.tickCount + PROWL_INTERVAL;
			Vec3 away = nester.position().subtract(target.position()).horizontal().normalize();
			Vec3 spot = target.position().add(away.yRot((clockwise ? PROWL_ARC : -PROWL_ARC) * Mth.DEG_TO_RAD).scale(PROWL_RADIUS));
			nester.getNavigation().moveTo(spot.x, spot.y, spot.z, PROWL_SPEED);
		}
	}
}
