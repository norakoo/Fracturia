package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Les coups d'un Humbler Imago, côté serveur. Les instants viennent des animations, en ticks. */
final class ImagoAttacks {
	static final int IMPACT_HIT = 29;
	private static final float IMPACT_DAMAGE = 12.0F;
	private static final double IMPACT_RADIUS = 3.2;
	private static final double IMPACT_PUSH = 0.9;
	private static final double WAVE_SPEED = 0.82;
	private static final double WAVE_RADIUS = 24.0;
	private static final double WAVE_HEIGHT = 1.5;

	static final int FLICK_THROW = 24;
	private static final int FLICK_SHOVE = 28;
	private static final float FLICK_DAMAGE = 8.0F;
	private static final double FLICK_RANGE = 17.0;
	private static final float FLICK_ANGLE = 34.0F;
	private static final double FLICK_PUSH = 2.6;
	private static final int EMBERS = 5;
	private static final float EMBER_SPREAD = 12.0F;
	private static final float EMBER_DAMAGE = 5.0F;
	private static final double EMBER_SPEED = 0.95;
	/** Ses pattes s'arrêtent ici, devant lui. */
	private static final double EMBER_START = 10.3;
	private static final double EMBER_START_HEIGHT = 5.5;
	private static final double EMBER_DEFAULT_RANGE = 22.0;

	static final int SPRAY_RELEASE = 29;
	private static final int FIRST_TURRET = 34;
	private static final int TURRET_INTERVAL = 3;
	private static final int TURRETS = 6;
	private static final double TURRET_DISTANCE = 19.0;
	private static final double SPRAY_RANGE = 34.0;
	private static final double SPRAY_DEFAULT_RANGE = 16.0;

	static final int MYRIAD_START = 23;
	static final int MYRIAD_END = 70;
	private static final int STOMP_INTERVAL = 4;
	private static final float STOMP_DAMAGE = 6.0F;
	private static final double STOMP_RADIUS = 2.8;
	/** Le premier cristal éclate à cet instant, puis les autres à la suite. */
	private static final int CRYSTALS_BURST = 81;
	private static final int CRYSTAL_ROWS = 8;

	private final HumblerImago imago;

	ImagoAttacks(HumblerImago imago) {
		this.imago = imago;
	}

	void tick(ServerLevel level, HumblerImagoAction action, int ticks) {
		switch (action) {
			case LIMB_IMPACT -> tickImpact(level, ticks);
			case FLICK -> tickFlick(level, ticks);
			case TOXIC_SPRAY -> tickSpray(level, ticks);
			case MYRIAD_STOMPS -> tickMyriad(level, ticks);
			default -> {
			}
		}
	}

	boolean canHarm(LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof SiftCreature) && imago.canAttack(victim) && !victim.isSpectator();
	}

	// ---- Limb Impact

	private void tickImpact(ServerLevel level, int ticks) {
		if (ticks == 6) {
			sound(imago.position(), SoundEvents.RAVAGER_ROAR, 2.5F, 0.6F);
		} else if (ticks == IMPACT_HIT) {
			ImagoAim aim = imago.aim();
			Vec3 at = imago.around(aim.angle(), aim.distance());
			sound(at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 4.0F, 0.5F);
			sound(at, SoundEvents.FIRECHARGE_USE, 3.0F, 0.6F);
			strike(level, at, IMPACT_RADIUS, IMPACT_DAMAGE, IMPACT_PUSH);
			FireWave.spread(level, imago, at, WAVE_SPEED, WAVE_RADIUS, WAVE_HEIGHT);
		}
	}

	/** Blesse et repousse tout ce qui se trouve autour d'un point du sol. */
	private void strike(ServerLevel level, Vec3 at, double radius, float damage, double push) {
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, 2.5, radius), this::canHarm)) {
			Vec3 way = victim.position().subtract(at);
			if (way.horizontalDistance() <= radius && victim.hurtServer(level, imago.damageSources().mobAttack(imago), damage)) {
				shove(victim, way, push, 0.45);
			}
		}
	}

	private static void shove(LivingEntity victim, Vec3 way, double push, double lift) {
		Vec3 out = way.multiply(1.0, 0.0, 1.0).normalize().scale(push);
		victim.push(out.x, lift, out.z);
		victim.syncVelocity = true;
	}

	// ---- Flick

	private void tickFlick(ServerLevel level, int ticks) {
		if (ticks == 4) {
			sound(imago.position(), SoundEvents.RAVAGER_ATTACK, 3.0F, 0.5F);
		} else if (ticks == FLICK_THROW) {
			sound(imago.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.4F);
			sound(imago.position(), SoundEvents.FIRECHARGE_USE, 3.0F, 0.8F);
			throwEmbers(level);
		} else if (ticks == FLICK_SHOVE) {
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(imago.position(), imago.position()).inflate(FLICK_RANGE, 6.0, FLICK_RANGE), this::isSwept)) {
				if (victim.hurtServer(level, imago.damageSources().mobAttack(imago), FLICK_DAMAGE)) {
					shove(victim, victim.position().subtract(imago.position()), FLICK_PUSH, 0.55);
				}
			}
		}
	}

	private boolean isSwept(LivingEntity victim) {
		Vec3 way = victim.position().subtract(imago.position());
		float angle = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F - imago.yBodyRot - imago.aim().angle();
		return canHarm(victim) && way.horizontalDistance() <= FLICK_RANGE && Mth.abs(Mth.wrapDegrees(angle)) <= FLICK_ANGLE;
	}

	/** Cinq boulets de braise en éventail, qui retombent à la distance de sa cible. */
	private void throwEmbers(ServerLevel level) {
		LivingEntity target = imago.prey();
		Vec3 way = target == null ? imago.around(imago.aim().angle(), EMBER_DEFAULT_RANGE).subtract(imago.position()) : target.position().subtract(imago.position());
		double range = Math.max(EMBER_START + 4.0, way.horizontalDistance());
		float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
		for (int i = 0; i < EMBERS; i++) {
			Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw + (i - EMBERS / 2) * EMBER_SPREAD);
			Vec3 from = imago.position().add(ahead.scale(EMBER_START)).add(0.0, EMBER_START_HEIGHT, 0.0);
			ImagoBolt.lob(level, imago, from, imago.position().add(ahead.scale(range)).add(0.0, way.y, 0.0), EMBER_SPEED, EMBER_DAMAGE);
		}
	}

	// ---- Toxic Spray

	private void tickSpray(ServerLevel level, int ticks) {
		if (ticks == 4) {
			sound(imago.position(), SoundEvents.SNIFFER_SCENTING, 4.0F, 0.4F);
		} else if (ticks == SPRAY_RELEASE) {
			sound(imago.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 4.0F, 0.5F);
			sound(imago.position(), SoundEvents.SNIFFER_HURT, 3.0F, 0.4F);
			LivingEntity target = imago.prey();
			boolean near = target != null && target.position().subtract(imago.position()).horizontalDistance() < SPRAY_RANGE;
			SporeBreath.release(level, imago, near ? target.position() : imago.around(imago.aim().angle(), SPRAY_DEFAULT_RANGE));
		}
		int turret = ticks - FIRST_TURRET;
		if (turret >= 0 && turret % TURRET_INTERVAL == 0 && turret / TURRET_INTERVAL < TURRETS) {
			raiseTurret(level, turret / TURRET_INTERVAL);
		}
	}

	/** Une tourelle à chacune des six places autour de l'arène, si la précédente a été détruite. */
	private void raiseTurret(ServerLevel level, int index) {
		Vec3 at = imago.around(30.0F + index * 360.0F / TURRETS, TURRET_DISTANCE);
		if (level.getEntitiesOfClass(CarapaceTurret.class, new AABB(at, at).inflate(5.0), CarapaceTurret::isAlive).isEmpty()) {
			CarapaceTurret.raise(level, at, imago);
		}
	}

	// ---- Myriad Stomps

	private void tickMyriad(ServerLevel level, int ticks) {
		if (ticks == 4) {
			sound(imago.position(), SoundEvents.RAVAGER_ROAR, 5.0F, 0.5F);
		}
		if (ticks >= MYRIAD_START && ticks <= MYRIAD_END && (ticks - MYRIAD_START) % STOMP_INTERVAL == 0) {
			Vec3 foot = imago.foot((ticks - MYRIAD_START) / STOMP_INTERVAL % 4);
			sound(foot, SoundEvents.MACE_SMASH_GROUND, 3.0F, 0.5F + 0.2F * imago.getRandom().nextFloat());
			for (int i = 0; i < 4; i++) {
				strike(level, imago.foot(i), STOMP_RADIUS, STOMP_DAMAGE, 0.6);
			}
		}
		// Les cristaux poussent de plus en plus loin devant lui, puis éclatent dans le même ordre
		for (int row = 0; row < CRYSTAL_ROWS; row++) {
			for (int side = -1; side <= 1; side += 2) {
				if (ticks == 29 + row * 5 + side) {
					double aside = side * (2.9 + 1.5 * (row % 2) + 0.35 * row);
					crystal(level, imago.point(aside, 9.8 + 2.3 * row), CRYSTALS_BURST + 3 * row + side - ticks);
				}
				if (row < 3 && ticks == 34 + row * 9 + side) {
					crystal(level, imago.point(side * (8.6 + 2.0 * row), 6.3 + 3.0 * row), CRYSTALS_BURST + 20 + 3 * row + side - ticks);
				}
			}
		}
	}

	private void crystal(ServerLevel level, Vec3 at, int fuse) {
		ImagoCrystal.grow(level, imago, at, fuse);
	}

	private void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
		imago.level().playSound(null, at.x, at.y, at.z, sound, imago.getSoundSource(), volume, pitch);
	}
}
