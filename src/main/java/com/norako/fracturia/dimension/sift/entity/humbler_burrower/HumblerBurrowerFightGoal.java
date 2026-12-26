package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Le combat d'un Humbler Burrower. Sous terre, il tourne autour de sa cible, lui passe dessus avec sa nageoire, puis jaillit
 * sous elle. À la surface, il lance du poison et des Mites, puis replonge.
 */
final class HumblerBurrowerFightGoal extends Goal {
	/** Ce qu'il fait sous terre. */
	private enum Hunt {
		CIRCLE, CHARGE, STALK
	}

	private static final double CIRCLE_RADIUS = 5.0;
	private static final double CIRCLE_SPEED = 0.34;
	private static final float CIRCLE_TURN = 14.0F;
	private static final int CIRCLE_TICKS = 55;
	private static final int CIRCLE_AGAIN_TICKS = 32;
	/** Une grande paroi ou le vide l'arrête : il repart dans l'autre sens, mais pas plus souvent que cela. */
	private static final int REVERSE_COOLDOWN = 12;
	private static final double OTHER_FLOOR = 2.0;
	private static final double CHASE_SPEED = 0.5;
	private static final double CHASE_DISTANCE = 11.0;

	/** Il vise un instant, puis file tout droit : on peut s'écarter. */
	private static final int AIM_TICKS = 8;
	private static final double AIM_SPEED = 0.14;
	private static final int CHARGE_TICKS = 30;
	private static final double CHARGE_SPEED = 0.62;
	private static final double CHARGE_OVERSHOOT = 4.0;

	private static final double STALK_SPEED = 0.5;
	private static final double STALK_REACH = 0.8;
	private static final int STALK_TICKS = 60;

	/** Temps à la surface, après avoir jailli. */
	private static final int SURFACE_TICKS = 180;
	private static final double DIG_DISTANCE = 20.0;
	private static final double THROW_DISTANCE = 16.0;
	private static final double CLOSE_ENOUGH = 6.0;
	private static final double WALK_SPEED = 1.0;
	private static final int REST = 14;
	private static final int SUMMON_INTERVAL = 500;
	/** Il n'appelle des Mites que s'il y a de la place pour au moins autant d'entre elles. */
	private static final int SUMMON_ROOM = 3;
	private static final int PATH_INTERVAL = 8;

	private final HumblerBurrower burrower;
	private Hunt hunt;
	private int huntUntil;
	private int chargeStart;
	private int passes;
	private int spin = 1;
	private int nextReverse;

	private int surfaceUntil;
	private int restUntil;
	private int nextSummon;
	private int nextPath;

	HumblerBurrowerFightGoal(HumblerBurrower burrower) {
		this.burrower = burrower;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = burrower.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		burrower.setAggressive(true);
		hunt = null;
		nextPath = 0;
	}

	@Override
	public void stop() {
		burrower.setAggressive(false);
		burrower.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = burrower.getTarget();
		if (target == null) {
			return;
		}
		if (burrower.action() == HumblerBurrowerAction.BURIED) {
			hunt(target);
		} else if (burrower.action() == HumblerBurrowerAction.NONE) {
			hunt = null;
			fightOnSurface(target);
		}
	}

	// ---- Sous terre

	private void hunt(LivingEntity target) {
		int now = burrower.tickCount;
		if (hunt == null) {
			passes = 1 + burrower.getRandom().nextInt(2);
			spin = burrower.getRandom().nextBoolean() ? 1 : -1;
			circle(CIRCLE_TICKS);
		}
		burrower.sneak(hunt == Hunt.STALK);
		if (burrower.isClimbing()) {
			// Il finit d'abord de longer la paroi
			huntUntil++;
			return;
		}
		Vec3 way = target.position().subtract(burrower.position()).multiply(1.0, 0.0, 1.0);
		// Sa cible est plus haut ou plus bas : il franchit la paroi qui les sépare
		boolean elsewhere = Math.abs(target.getY() - burrower.getY()) > OTHER_FLOOR;
		switch (hunt) {
			case CIRCLE -> tickCircle(way, now, elsewhere);
			case CHARGE -> tickCharge(way, now, elsewhere);
			case STALK -> tickStalk(way, now);
		}
	}

	private void circle(int ticks) {
		hunt = Hunt.CIRCLE;
		huntUntil = burrower.tickCount + ticks;
	}

	private void tickCircle(Vec3 way, int now, boolean elsewhere) {
		double distance = way.length();
		if (distance > CHASE_DISTANCE) {
			if (!burrower.swim(way, CHASE_SPEED, CIRCLE_TURN, true)) {
				emerge(now);
			}
			return;
		}
		if (now >= huntUntil) {
			chargeStart = now;
			hunt = passes-- > 0 ? Hunt.CHARGE : Hunt.STALK;
			huntUntil = now + (hunt == Hunt.CHARGE ? CHARGE_TICKS : STALK_TICKS);
			return;
		}
		Vec3 toward = way.normalize();
		Vec3 around = new Vec3(-toward.z, 0.0, toward.x).scale(spin);
		double pull = Mth.clamp((distance - CIRCLE_RADIUS) / 2.0, -1.0, 1.0);
		if (!burrower.swim(around.add(toward.scale(pull)), CIRCLE_SPEED, CIRCLE_TURN, elsewhere) && now >= nextReverse) {
			spin = -spin;
			nextReverse = now + REVERSE_COOLDOWN;
		}
	}

	private void tickCharge(Vec3 way, int now, boolean elsewhere) {
		if (now - chargeStart < AIM_TICKS) {
			burrower.swim(way, AIM_SPEED, 30.0F, elsewhere);
			return;
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0F, burrower.yBodyRot);
		boolean past = way.dot(ahead) < 0.0 && way.length() > CHARGE_OVERSHOOT;
		if (past || now >= huntUntil || !burrower.swim(ahead, CHARGE_SPEED, 0.0F, elsewhere)) {
			circle(CIRCLE_AGAIN_TICKS);
		}
	}

	private void tickStalk(Vec3 way, int now) {
		if (way.length() > STALK_REACH && now < huntUntil && burrower.swim(way, Math.min(STALK_SPEED, way.length()), 40.0F, true)) {
			return;
		}
		emerge(now);
	}

	private void emerge(int now) {
		burrower.setDeltaMovement(0.0, burrower.getDeltaMovement().y, 0.0);
		burrower.begin(HumblerBurrowerAction.EMERGE);
		surfaceUntil = now + SURFACE_TICKS;
	}

	// ---- À la surface

	private void fightOnSurface(LivingEntity target) {
		int now = burrower.tickCount;
		double distance = burrower.distanceTo(target);
		burrower.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (now >= surfaceUntil || distance > DIG_DISTANCE) {
			burrower.getNavigation().stop();
			burrower.turnTo(target, 30.0F);
			burrower.begin(HumblerBurrowerAction.DIG);
		} else if (now >= restUntil && distance <= THROW_DISTANCE && burrower.hasLineOfSight(target)) {
			burrower.getNavigation().stop();
			attack(now);
			restUntil = now + burrower.action().ticks() + REST;
		} else if (distance > CLOSE_ENOUGH && now >= nextPath) {
			nextPath = now + PATH_INTERVAL;
			burrower.getNavigation().moveTo(target, WALK_SPEED);
		} else if (distance <= CLOSE_ENOUGH) {
			burrower.getNavigation().stop();
			burrower.turnTo(target, 8.0F);
		}
	}

	private void attack(int now) {
		if (now >= nextSummon && BurrowerMites.room(burrower) >= SUMMON_ROOM) {
			nextSummon = now + SUMMON_INTERVAL;
			burrower.begin(HumblerBurrowerAction.SUMMON);
		} else {
			burrower.begin(HumblerBurrowerAction.POISON);
		}
	}
}
