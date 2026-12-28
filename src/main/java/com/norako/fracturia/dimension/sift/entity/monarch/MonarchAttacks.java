package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Les quatre attaques du Monarch et de son Echo, tick par tick. Tous les temps sont ceux des animations. */
final class MonarchAttacks {
	/** Un coup : ses dégâts, et la force avec laquelle il repousse. */
	private record Blow(float damage, double push, double lift) {
	}

	/** Une course : entre ces deux ticks, il avance de tant de blocs. Il part plus vite qu'il n'arrive si ease dépasse 1. */
	private record Run(int start, int end, double length, double ease) {
		private double step(int tick) {
			return tick < start || tick >= end ? 0.0 : at(tick + 1) - at(tick);
		}

		private double at(int tick) {
			double way = (tick - start) / (double) (end - start);
			return length * (1.0 - Math.pow(1.0 - way, ease));
		}
	}

	// Heel Stomp
	private static final int HEEL = 12;
	private static final int HEEL_SPIN = 15;
	private static final int HEEL_SPIN_END = 24;
	private static final double HEEL_RADIUS = 4.2;
	private static final Blow HEEL_BLOW = new Blow(10.0F, 1.1, 0.4);

	// Dash Strike
	private static final int DASH_AIMED = 14;
	private static final Run DASH = new Run(19, 32, 9.4, 1.7);
	private static final double DASH_RADIUS = 2.4;
	private static final Blow DASH_BLOW = new Blow(14.0F, 1.0, 0.45);

	// Hover Loop
	private static final Run HOVER = new Run(19, 41, 7.0, 1.1);
	private static final double HOVER_RADIUS = 3.6;
	/** Il tourne vers sa cible en avançant, mais lentement. */
	private static final float HOVER_TURN = 4.0F;
	private static final Blow HOVER_BLOW = new Blow(12.0F, 1.2, 0.45);
	/** Les plumes se forment sur un cercle, au milieu de sa course. */
	private static final double FEATHER_CIRCLE = 2.75;

	// Calamity Combo
	private static final int COMBO_AIMED = 18;
	private static final Run COMBO_STEP = new Run(20, 23, 0.75, 1.0);
	private static final int FIRST_SLASH = 22;
	private static final Run COMBO_DASH = new Run(32, 48, 7.0, 1.6);
	private static final int COMBO_SPIN = 34;
	private static final Run LAST_STEP = new Run(55, 58, 1.0, 1.0);
	private static final int LAST_SLASH = 57;
	private static final double SLASH_REACH = 5.0;
	/** Ses griffes touchent ce qui est devant lui : 0,3 donne un peu plus de 70 degrés de chaque côté. */
	private static final double SLASH_ARC = 0.3;
	private static final double COMBO_RADIUS = 3.2;
	private static final Blow FIRST_BLOW = new Blow(10.0F, 0.3, 0.1);
	private static final Blow SPIN_BLOW = new Blow(10.0F, 0.9, 0.3);
	private static final Blow LAST_BLOW = new Blow(14.0F, 1.4, 0.5);

	private static final int FEATHERS = 8;
	/** Les plumes se forment cinq secondes après l'attaque, l'une après l'autre. */
	private static final int FEATHER_DELAY = 100;
	private static final int FEATHER_INTERVAL = 3;
	private static final double FEATHER_HEIGHT = 1.8;

	/** Arrêté par un mur : il lui reste moins que cette part de son élan. */
	private static final double CRASHED = 0.2;
	/** Il ne se jette pas dans un trou plus profond que ça. */
	private static final int MAX_FALL = 4;
	private static final int HEAL_SPARKS = 14;
	private static final int HEAL_COLOR = 0x78FF96;
	private static final DustParticleOptions MINT_SPARK = new DustParticleOptions(0x96F0CD, 1.4F);

	private final MonarchBody monarch;
	/** Ceux que le coup en cours a déjà touchés : chacun n'en prend qu'un. */
	private final Set<LivingEntity> struck = new HashSet<>();
	/** Par où il est passé pendant sa course, pour y former ses plumes. */
	private final List<Vec3> path = new ArrayList<>();
	private double lastStep;

	MonarchAttacks(MonarchBody monarch) {
		this.monarch = monarch;
	}

	void reset() {
		struck.clear();
		path.clear();
		lastStep = 0.0;
	}

	void tick(ServerLevel level, MonarchAction action, int tick) {
		switch (action) {
			case HEEL_STOMP -> heelStomp(level, tick);
			case DASH_STRIKE -> dashStrike(level, tick);
			case HOVER_LOOP -> hoverLoop(level, tick);
			case CALAMITY_COMBO -> calamityCombo(level, tick);
			default -> {
			}
		}
	}

	private void heelStomp(ServerLevel level, int tick) {
		if (tick < HEEL) {
			aim(6.0F);
		} else if (tick == HEEL) {
			monarch.playSound(SoundEvents.MACE_SMASH_GROUND, 2.0F, 0.7F);
			dust(level, 30, 1.2);
		} else if (tick >= HEEL_SPIN && tick < HEEL_SPIN_END) {
			whoosh(tick, HEEL_SPIN);
			hit(level, HEEL_BLOW, around(HEEL_RADIUS));
		}
	}

	private void dashStrike(ServerLevel level, int tick) {
		if (tick < DASH_AIMED) {
			aim(8.0F);
		} else if (tick >= DASH.start && tick < DASH.end) {
			if (tick == DASH.start) {
				launch(level);
			}
			whoosh(tick, DASH.start);
			run(level, DASH, tick);
			hit(level, DASH_BLOW, around(DASH_RADIUS));
		} else if (tick == DASH.end) {
			Vec3 side = monarch.ahead().yRot(Mth.HALF_PI);
			for (int i = 0; i < FEATHERS && !path.isEmpty(); i++) {
				Vec3 at = path.get(i * path.size() / FEATHERS);
				feather(level, at.add(side.scale(i % 2 == 0 ? 0.9 : -0.9)), i);
			}
		}
	}

	private void hoverLoop(ServerLevel level, int tick) {
		if (tick < HOVER.start) {
			aim(8.0F);
		} else if (tick < HOVER.end) {
			if (tick == HOVER.start) {
				launch(level);
			}
			aim(HOVER_TURN);
			whoosh(tick, HOVER.start);
			run(level, HOVER, tick);
			hit(level, HOVER_BLOW, around(HOVER_RADIUS));
		} else if (tick == HOVER.end && !path.isEmpty()) {
			Vec3 center = path.get(path.size() / 2);
			for (int i = 0; i < FEATHERS; i++) {
				float angle = Mth.TWO_PI * i / FEATHERS;
				feather(level, center.add(Mth.cos(angle) * FEATHER_CIRCLE, 0.0, Mth.sin(angle) * FEATHER_CIRCLE), i);
			}
		}
	}

	private void calamityCombo(ServerLevel level, int tick) {
		if (tick < COMBO_AIMED) {
			aim(8.0F);
		} else if (tick >= FIRST_SLASH + 2 && tick < COMBO_DASH.start || tick >= COMBO_DASH.end && tick < LAST_STEP.start) {
			aim(12.0F);
		}
		run(level, COMBO_STEP, tick);
		run(level, COMBO_DASH, tick);
		run(level, LAST_STEP, tick);
		if (tick == FIRST_SLASH) {
			slash(level, FIRST_BLOW);
		} else if (tick == COMBO_DASH.start) {
			struck.clear();
			launch(level);
		} else if (tick >= COMBO_SPIN && tick < COMBO_DASH.end) {
			whoosh(tick, COMBO_SPIN);
			hit(level, SPIN_BLOW, around(COMBO_RADIUS));
		} else if (tick == LAST_SLASH) {
			struck.clear();
			slash(level, LAST_BLOW);
			monarch.playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.5F, 0.7F);
		}
	}

	// ---- Déplacements

	private void aim(float maxTurn) {
		LivingEntity target = monarch.getTarget();
		if (target != null) {
			monarch.turnTo(target, maxTurn);
		}
	}

	private void launch(ServerLevel level) {
		monarch.playSound(SoundEvents.BREEZE_JUMP, 2.5F, 0.7F);
		monarch.playSound(SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.5F, 0.8F);
		dust(level, 24, 0.9);
	}

	/** Un pas de sa course, droit devant lui. Un mur ou le bord du vide l'arrête. */
	private void run(ServerLevel level, Run run, int tick) {
		double step = run.step(tick);
		if (step <= 0.0) {
			return;
		}
		boolean crashed = tick > run.start && monarch.horizontalCollision && monarch.getDeltaMovement().dot(monarch.ahead()) < lastStep * CRASHED;
		Vec3 way = monarch.ahead().scale(step);
		if (crashed || !hasGround(level, way)) {
			monarch.setDeltaMovement(0.0, monarch.getDeltaMovement().y, 0.0);
			return;
		}
		lastStep = step;
		path.add(monarch.position());
		monarch.setDeltaMovement(way.x, monarch.getDeltaMovement().y, way.z);
	}

	private boolean hasGround(ServerLevel level, Vec3 way) {
		return !level.noCollision(monarch, monarch.getBoundingBox().move(way).expandTowards(0.0, -MAX_FALL, 0.0));
	}

	// ---- Coups

	/** Tout autour de lui, jusqu'à cette distance. */
	private Predicate<LivingEntity> around(double radius) {
		return victim -> {
			AABB box = victim.getBoundingBox();
			double x = Mth.clamp(monarch.getX(), box.minX, box.maxX) - monarch.getX();
			double z = Mth.clamp(monarch.getZ(), box.minZ, box.maxZ) - monarch.getZ();
			return x * x + z * z <= radius * radius;
		};
	}

	private void slash(ServerLevel level, Blow blow) {
		monarch.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.6F);
		Vec3 ahead = monarch.ahead();
		hit(level, blow, around(SLASH_REACH).and(victim -> monarch.position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().dot(ahead) >= SLASH_ARC));
		Vec3 front = monarch.position().add(ahead.scale(3.0));
		level.sendParticles(ParticleTypes.SWEEP_ATTACK, front.x, monarch.getY() + 1.4, front.z, 5, 0.9, 0.5, 0.9, 0.0);
	}

	private void hit(ServerLevel level, Blow blow, Predicate<LivingEntity> reached) {
		AABB around = monarch.getBoundingBox().inflate(SLASH_REACH, 0.5, SLASH_REACH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, victim -> canHurt(victim) && reached.test(victim) && monarch.hasLineOfSight(victim))) {
			if (struck.add(victim)) {
				strike(level, victim, blow);
			}
			if (monarch.action() == MonarchAction.STUN) {
				return;
			}
		}
	}

	static boolean canHurt(LivingEntity victim) {
		return !(victim instanceof SiftCreature) && victim.isAlive() && !victim.isSpectator();
	}

	private void strike(ServerLevel level, LivingEntity victim, Blow blow) {
		// Un coup reçu juste avant ne protège pas de celui-ci
		victim.damageCooldownTime = 0;
		float before = life(victim);
		if (victim.hurtServer(level, monarch.damageSources().mobAttack(monarch), blow.damage * monarch.power())) {
			Vec3 away = monarch.position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().add(monarch.ahead().scale(0.5)).normalize();
			victim.setDeltaMovement(away.x * blow.push, blow.lift, away.z * blow.push);
			victim.syncVelocity = true;
			monarch.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.5F, 0.6F);
			level.sendParticles(MINT_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 18, 0.4, 0.5, 0.4, 0.0);
			drain(level, monarch, victim, before);
		}
	}

	static float life(LivingEntity victim) {
		return victim.getHealth() + victim.getAbsorptionAmount();
	}

	/** La vie qu'un joueur vient de perdre part vers le Monarch. */
	static void drain(ServerLevel level, MonarchBody monarch, LivingEntity victim, float before) {
		MonarchBody healed = monarch.healed();
		float lost = before - life(victim);
		if (!(victim instanceof Player) || healed == null || !healed.isAlive() || lost <= 0.0F) {
			return;
		}
		healed.heal(lost);
		TrailParticleOption spark = new TrailParticleOption(healed.position().add(0.0, healed.getBbHeight() * 0.7, 0.0), HEAL_COLOR, 16);
		level.sendParticles(spark, victim.getX(), victim.getY(0.6), victim.getZ(), HEAL_SPARKS, 0.4, 0.5, 0.4, 0.0);
	}

	private void feather(ServerLevel level, Vec3 ground, int index) {
		MonarchFeather.form(level, monarch, ground.add(0.0, FEATHER_HEIGHT + 0.35 * (index % 3), 0.0), FEATHER_DELAY + index * FEATHER_INTERVAL);
	}

	// ---- Bruits et poussière

	private void whoosh(int tick, int start) {
		if ((tick - start) % 4 == 0) {
			monarch.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F);
		}
	}

	private void dust(ServerLevel level, int count, double spread) {
		level.sendParticles(ParticleTypes.POOF, monarch.getX(), monarch.getY() + 0.1, monarch.getZ(), count, spread, 0.1, spread, 0.06);
		level.sendParticles(ParticleTypes.SCULK_SOUL, monarch.getX(), monarch.getY() + 0.2, monarch.getZ(), count / 4, spread, 0.1, spread, 0.03);
	}
}
