package com.norako.fracturia.dimension.sift.entity.harmonizer;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Le combat d'un Harmonizer : il s'approche, et choisit entre le vortex, les liens, le cri et la tentacule. */
final class HarmonizerFightGoal extends Goal {
	private static final double CHASE_SPEED = 1.9;
	/** Il s'arrête à cette distance de sa cible, et la frappe un peu avant. */
	private static final double CLOSE_ENOUGH = 3.0;
	private static final double STRIKE_DISTANCE = 4.8;
	private static final double CRY_DISTANCE = 14.0;
	/** L'orbe attire plus loin : il attend d'être sûr de prendre sa cible. */
	private static final double VORTEX_DISTANCE = 8.5;

	/** Temps entre deux emplois de la même attaque, et pause après chacune. */
	private static final int VORTEX_INTERVAL = 400;
	private static final int CRY_INTERVAL = 500;
	private static final int REST = 25;
	private static final int PATH_INTERVAL = 5;

	private final Harmonizer harmonizer;
	private int nextVortex;
	private int nextCry;
	private int restUntil;
	private int nextPath;

	HarmonizerFightGoal(Harmonizer harmonizer) {
		this.harmonizer = harmonizer;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = harmonizer.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		harmonizer.setAggressive(true);
		nextPath = 0;
	}

	@Override
	public void stop() {
		harmonizer.setAggressive(false);
		harmonizer.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = harmonizer.getTarget();
		if (target == null) {
			return;
		}
		harmonizer.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = harmonizer.position().subtract(target.position()).horizontalDistance();
		if (harmonizer.tickCount >= restUntil && harmonizer.hasLineOfSight(target) && attack(target, distance)) {
			harmonizer.getNavigation().stop();
			restUntil = harmonizer.tickCount + harmonizer.action().ticks() + REST;
		} else {
			approach(target, distance);
		}
	}

	/** Le vortex passe d'abord : c'est aussi par lui qu'il ouvre le combat. */
	private boolean attack(LivingEntity target, double distance) {
		int now = harmonizer.tickCount;
		if (now >= nextVortex && distance <= VORTEX_DISTANCE) {
			nextVortex = now + VORTEX_INTERVAL;
			harmonizer.openVortex();
		} else if (nextVortex > 0 && now >= nextCry && distance <= CRY_DISTANCE) {
			nextCry = now + CRY_INTERVAL;
			harmonizer.summon();
		} else if (harmonizer.links().isReady()) {
			harmonizer.link();
		} else if (distance <= STRIKE_DISTANCE) {
			harmonizer.strike(target);
		} else {
			return false;
		}
		return true;
	}

	private void approach(LivingEntity target, double distance) {
		if (distance <= CLOSE_ENOUGH) {
			harmonizer.getNavigation().stop();
		} else if (harmonizer.tickCount >= nextPath) {
			nextPath = harmonizer.tickCount + PATH_INTERVAL;
			harmonizer.getNavigation().moveTo(target, CHASE_SPEED);
		}
	}
}
