package com.norako.fracturia.dimension.sift.entity.scavenger;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Il tourne autour de sa cible en gardant ses distances, lui lance ses projectiles, et file en arrière dès qu'elle approche. */
final class ScavengerAttackGoal extends Goal {
	private static final double SPEED = 1.35;

	/** Distances de ses projectiles, en blocs, et temps entre deux lancers, en ticks. */
	private static final double MIN_CAST_DISTANCE = 5.0;
	private static final double MAX_CAST_DISTANCE = 16.0;
	private static final int CAST_INTERVAL = 100;
	private static final int FIRST_CAST = 15;

	private static final double DODGE_DISTANCE = 4.0;
	private static final int DODGE_REST = 80;

	/** Il essaie de rester entre ces deux distances. */
	private static final double TOO_CLOSE = 8.0;
	private static final double TOO_FAR = 12.0;

	private static final int PATH_INTERVAL = 10;
	/** Il passe d'un point à l'autre d'un cercle autour de sa cible. */
	private static final double PROWL_DISTANCE = 10.0;
	private static final float PROWL_TURN = 30.0F * Mth.DEG_TO_RAD;

	private final Scavenger scavenger;
	private int nextPath;
	private int nextCast;
	private int nextDodge;
	private int prowlSide = 1;

	ScavengerAttackGoal(Scavenger scavenger) {
		this.scavenger = scavenger;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = scavenger.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		scavenger.setAggressive(true);
		nextPath = 0;
		nextCast = Math.max(nextCast, scavenger.tickCount + FIRST_CAST);
	}

	@Override
	public void stop() {
		scavenger.setAggressive(false);
		scavenger.getNavigation().stop();
	}

	/** N'est pas appelé pendant ses actions : il ne reprend la main qu'une fois celles-ci finies. */
	@Override
	public void tick() {
		LivingEntity target = scavenger.getTarget();
		if (target == null) {
			return;
		}
		scavenger.getLookControl().setLookAt(target, 30.0F, 30.0F);
		int now = scavenger.tickCount;
		double distance = scavenger.distanceTo(target);
		boolean visible = scavenger.hasLineOfSight(target);
		if (now >= nextDodge && distance <= DODGE_DISTANCE && visible) {
			scavenger.getNavigation().stop();
			scavenger.dodge(target);
			nextDodge = now + ScavengerAction.DODGE.ticks() + DODGE_REST;
			nextPath = 0;
			prowlSide = scavenger.getRandom().nextBoolean() ? 1 : -1;
		} else if (now >= nextCast && distance >= MIN_CAST_DISTANCE && distance <= MAX_CAST_DISTANCE && visible) {
			scavenger.getNavigation().stop();
			scavenger.cast(target);
			nextCast = now + CAST_INTERVAL;
			nextPath = 0;
		} else if (now >= nextPath) {
			nextPath = now + PATH_INTERVAL;
			keepDistance(target, distance, visible);
		}
	}

	private void keepDistance(LivingEntity target, double distance, boolean visible) {
		if (distance > TOO_FAR || !visible) {
			scavenger.getNavigation().moveTo(target, SPEED);
		} else if (distance < TOO_CLOSE) {
			retreat(target);
		} else {
			prowl(target);
		}
	}

	private void retreat(LivingEntity target) {
		Vec3 refuge = DefaultRandomPos.getPosAway(scavenger, 10, 5, target.position());
		if (refuge != null) {
			scavenger.getNavigation().moveTo(refuge.x, refuge.y, refuge.z, SPEED);
		}
	}

	private void prowl(LivingEntity target) {
		double angle = Mth.atan2(scavenger.getZ() - target.getZ(), scavenger.getX() - target.getX()) + prowlSide * PROWL_TURN;
		double x = target.getX() + Math.cos(angle) * PROWL_DISTANCE;
		double z = target.getZ() + Math.sin(angle) * PROWL_DISTANCE;
		if (!scavenger.getNavigation().moveTo(x, target.getY(), z, SPEED)) {
			prowlSide = -prowlSide;
		}
	}
}
