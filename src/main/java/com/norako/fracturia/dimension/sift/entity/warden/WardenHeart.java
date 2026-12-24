package com.norako.fracturia.dimension.sift.entity.warden;

import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;

/** Le point faible du Warden : son cœur, visible quand sa cage thoracique s'ouvre avant l'onde sonique. */
public final class WardenHeart {
	/** Un coup plus faible ne suffit pas à l'étourdir. */
	public static final float MIN_DAMAGE = 5.0F;
	/** Dégâts d'un coup au cœur, et de tous les coups pendant l'étourdissement. */
	public static final float WEAKNESS = 1.5F;

	private static final int OPENS = 6;
	private static final int CLOSES = 36;
	private static final double HEIGHT = 1.55;
	private static final double DEPTH = 0.35;
	/** Distance maximale entre la visée et le cœur. */
	private static final double RADIUS = 0.6;
	private static final double REACH = 6.0;

	private WardenHeart() {
	}

	public static boolean isExposed(Warden warden) {
		WardenAction action = WardenAction.of(warden);
		if (action == null || action.move() != WardenMove.SONIC_BOOM) {
			return false;
		}
		int elapsed = action.elapsed(warden);
		return elapsed >= OPENS && elapsed <= CLOSES;
	}

	/** Un coup compte si l'attaquant est devant et vise le cœur ; un projectile, si sa trajectoire y passe. */
	public static boolean isHitBy(Warden warden, DamageSource source) {
		Entity direct = source.getDirectEntity();
		if (direct == null || !isExposed(warden)) {
			return false;
		}
		Vec3 front = Vec3.directionFromRotation(0.0F, warden.yBodyRot);
		Vec3 heart = warden.position().add(front.scale(DEPTH)).add(0.0, HEIGHT, 0.0);
		if (direct instanceof LivingEntity attacker) {
			boolean ahead = attacker.position().subtract(warden.position()).dot(front) > 0.0;
			return ahead && distance(heart, attacker.getEyePosition(), attacker.getViewVector(1.0F), 0.0) <= RADIUS;
		}
		Vec3 flight = direct.getDeltaMovement().normalize();
		return flight.dot(front) < 0.0 && distance(heart, direct.position(), flight, -REACH) <= RADIUS;
	}

	private static double distance(Vec3 point, Vec3 origin, Vec3 direction, double from) {
		double along = Mth.clamp(point.subtract(origin).dot(direction), from, REACH);
		return origin.add(direction.scale(along)).distanceTo(point);
	}
}
