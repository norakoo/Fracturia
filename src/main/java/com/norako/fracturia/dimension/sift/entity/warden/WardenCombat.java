package com.norako.fracturia.dimension.sift.entity.warden;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.warden.WardenAi;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le combat d'un Warden, côté serveur : il choisit ses attaques et ne blesse qu'au moment de l'impact,
 * donc on peut les esquiver. Un coup au cœur pendant qu'il charge son onde sonique l'étourdit.
 */
public final class WardenCombat {
	// Instants des impacts, en ticks depuis le début du mouvement : ceux des animations.
	private static final int STRIKE_HIT = 9;
	private static final int SWEEP_FIRST = 10;
	private static final int SWEEP_SECOND = 20;
	private static final int SLAM_HIT = 19;
	private static final int SCREAM_HIT = 16;
	private static final int SONIC_SHOT = 34;
	private static final int SURFACE_BURST = 12;
	/** Il cesse de suivre sa cible du regard juste avant l'impact. */
	private static final int COMMIT = 4;
	private static final float TURN_SPEED = 15.0F;

	private static final double STRIKE_REACH = 2.4;
	private static final double SWEEP_REACH = 3.2;
	private static final double SWEEP_STEP = 0.45;
	private static final float SWEEP_DAMAGE = 0.6F;
	/** Les poings tombent devant lui ; l'onde de choc part de là et ne touche que ce qui est au sol. */
	private static final double SLAM_DISTANCE = 2.3;
	private static final double SLAM_CORE = 1.8;
	private static final int WAVE_TICKS = 8;
	private static final double WAVE_SPEED = 0.55;
	private static final double WAVE_HEIGHT = 0.6;
	private static final float WAVE_DAMAGE = 0.5F;
	private static final double WAVE_LIFT = 0.65;
	private static final double SCREAM_RANGE = 12.0;
	private static final double SCREAM_PUSH = 0.9;
	/** Le rayon sonique avance avec sa spirale lumineuse et blesse quand il atteint sa cible. */
	private static final double BEAM_SPEED = 4.0;
	private static final int BEAM_TICKS = 14;
	private static final double BEAM_RANGE = 15.0;
	private static final double BEAM_HEIGHT = 20.0;
	/** Il se prolonge derrière la cible. */
	private static final double BEAM_OVERSHOOT = 7.0;
	private static final float BEAM_DAMAGE = 10.0F;
	private static final double BEAM_PUSH = 2.5;
	private static final double BEAM_LIFT = 0.5;
	private static final double BURST_RANGE = 2.5;
	private static final float BURST_DAMAGE = 0.5F;

	// Temps avant de réutiliser chaque attaque.
	private static final int SWEEP_COOLDOWN = 120;
	private static final int SLAM_COOLDOWN = 200;
	private static final int SCREAM_COOLDOWN = 500;
	private static final int BURROW_COOLDOWN = 600;
	private static final int SONIC_COOLDOWN = 240;
	private static final int STUN_COOLDOWN = 300;

	/** Il plonge quand sa cible lui échappe depuis ce temps. */
	private static final int CHASE_PATIENCE = 100;
	private static final double BURROW_RANGE = 32.0;
	private static final int SURFACE_ATTEMPTS = 32;

	private final Warden warden;
	private final Set<LivingEntity> struck = new HashSet<>();
	private boolean leftArm;
	private int chaseTicks;
	private long nextSweep;
	private long nextSlam;
	private long nextScream;
	private long nextBurrow;
	private long nextSonic;
	private long nextStun;
	private @Nullable LivingEntity prey;
	private @Nullable Vec3 impact;
	private @Nullable LivingEntity beamTarget;

	public WardenCombat(Warden warden) {
		this.warden = warden;
	}

	public void tick(ServerLevel level) {
		WardenAction action = WardenAction.of(warden);
		if (warden.isDeadOrDying() || warden.isNoAi()) {
			if (action != null) {
				WardenAction.end(warden);
			}
			return;
		}
		if (warden.hasPose(Pose.SNIFFING) || warden.hasPose(Pose.ROARING)) {
			standStill();
		}
		if (action == null) {
			hunt(level);
			return;
		}
		WardenMove move = action.move();
		int elapsed = action.elapsed(warden);
		if (elapsed >= move.ticks()) {
			finish(level, move);
			return;
		}
		if (move.isPlanted()) {
			standStill();
		}
		perform(level, move, elapsed);
	}

	private void standStill() {
		warden.getNavigation().stop();
		warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}

	/** Sa cible est à portée de bras : choisit un coup. Les dégâts viendront à l'impact. */
	public boolean attack(ServerLevel level, LivingEntity target) {
		if (WardenAction.of(warden) != null) {
			return false;
		}
		long now = level.getGameTime();
		RandomSource random = warden.getRandom();
		if (now >= nextSonic) {
			// Sans ce souvenir, le Warden de base lance son onde sonique : c'est le moment de viser le cœur.
			warden.getBrain().eraseMemory(MemoryModuleType.SONIC_BOOM_COOLDOWN);
			return false;
		}
		boolean crowded = enemies(level, SWEEP_REACH).size() > 1;
		if (now >= nextSlam && random.nextFloat() < (crowded ? 0.7F : 0.35F)) {
			nextSlam = now + SLAM_COOLDOWN;
			begin(WardenMove.SLAM, target);
		} else if (now >= nextSweep && random.nextFloat() < (crowded ? 0.8F : 0.4F)) {
			nextSweep = now + SWEEP_COOLDOWN;
			begin(WardenMove.SWEEP, target);
		} else {
			leftArm = !leftArm;
			begin(leftArm ? WardenMove.STRIKE_LEFT : WardenMove.STRIKE_RIGHT, target);
		}
		return true;
	}

	/** Appelé quand un coup touche son cœur. */
	public void stun(ServerLevel level) {
		if (level.getGameTime() < nextStun || !warden.isAlive()) {
			return;
		}
		nextStun = level.getGameTime() + WardenMove.STUN.ticks() + STUN_COOLDOWN;
		warden.getBrain().stopAll(level, warden);
		begin(WardenMove.STUN, null);
		Vec3 chest = warden.position().add(front().scale(0.6)).add(0.0, 1.6, 0.0);
		level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 12, 0.2, 0.2, 0.2, 0.06);
	}

	/** À distance : le cri, ou la plongée quand sa cible lui échappe. */
	private void hunt(ServerLevel level) {
		long now = level.getGameTime();
		LivingEntity target = warden.getTarget();
		if (target == null || !warden.getBrain().isActive(Activity.FIGHT)) {
			chaseTicks = 0;
			nextSonic = now + SONIC_COOLDOWN;
			nextScream = Math.max(nextScream, now + SCREAM_COOLDOWN / 5);
			return;
		}
		chaseTicks = warden.isWithinMeleeAttackRange(target) ? 0 : chaseTicks + 1;
		if (now >= nextScream && warden.closerThan(target, SCREAM_RANGE) && warden.hasLineOfSight(target)) {
			nextScream = now + SCREAM_COOLDOWN;
			begin(WardenMove.SCREAM, target);
		} else if (chaseTicks > CHASE_PATIENCE && now >= nextBurrow && warden.onGround() && warden.closerThan(target, BURROW_RANGE)) {
			// Sans endroit où ressortir, il réessaiera un peu plus tard.
			nextBurrow = now + CHASE_PATIENCE;
			if (canDigAt(level, warden.getOnPos()) && surfacingSpot(level, target) != null) {
				nextBurrow = now + BURROW_COOLDOWN;
				warden.getBrain().stopAll(level, warden);
				begin(WardenMove.BURROW, target);
			}
		}
	}

	private void begin(WardenMove move, @Nullable LivingEntity target) {
		prey = target;
		impact = null;
		struck.clear();
		chaseTicks = 0;
		SonicBoom.setCooldown(warden, move.ticks() + SonicBoom.COOLDOWN);
		WardenAction.begin(warden, move);
	}

	private void finish(ServerLevel level, WardenMove move) {
		if (move == WardenMove.BURROW) {
			surface(level);
			return;
		}
		if (move.isHelpless()) {
			WardenAi.setDigCooldown(warden);
		}
		WardenAction.end(warden);
	}

	private void perform(ServerLevel level, WardenMove move, int elapsed) {
		switch (move) {
			case STRIKE_RIGHT, STRIKE_LEFT -> {
				aim(elapsed, STRIKE_HIT);
				if (elapsed == STRIKE_HIT && prey != null && isInFront(prey, STRIKE_REACH, 0.2)) {
					land(level, prey, 1.0F, 0.6, 0.1);
				}
			}
			case SWEEP -> {
				aim(elapsed, SWEEP_SECOND);
				if (elapsed == SWEEP_FIRST - 3 || elapsed == SWEEP_SECOND - 3) {
					warden.push(front().scale(SWEEP_STEP));
				}
				if (elapsed == SWEEP_FIRST || elapsed == SWEEP_SECOND) {
					for (LivingEntity enemy : enemies(level, SWEEP_REACH)) {
						if (isInFront(enemy, SWEEP_REACH, 0.0)) {
							land(level, enemy, SWEEP_DAMAGE, 0.3, 0.1);
						}
					}
				}
			}
			case SLAM -> {
				aim(elapsed, SLAM_HIT);
				slam(level, elapsed - SLAM_HIT);
			}
			case SCREAM -> {
				aim(elapsed, SCREAM_HIT);
				if (elapsed == SCREAM_HIT) {
					scream(level);
				}
			}
			case SONIC_BOOM -> {
				prey = warden.getTarget();
				nextSonic = level.getGameTime() + SONIC_COOLDOWN;
				aim(elapsed, SONIC_SHOT);
				if (elapsed >= SONIC_SHOT - 2 * COMMIT && elapsed < SONIC_SHOT + BEAM_TICKS && prey != null) {
					lookAlongBeam(prey);
				}
				sonicBeam(level, elapsed - SONIC_SHOT);
			}
			case SURFACE -> {
				if (elapsed == SURFACE_BURST) {
					burst(level);
				}
			}
			case STUN, BURROW -> {
			}
		}
	}

	private void slam(ServerLevel level, int since) {
		if (since < 0 || since > WAVE_TICKS) {
			return;
		}
		if (since == 0) {
			impact = warden.position().add(front().scale(SLAM_DISTANCE));
		}
		if (impact == null) {
			return;
		}
		double radius = SLAM_CORE + since * WAVE_SPEED;
		ring(level, impact, radius);
		for (LivingEntity enemy : enemies(level, SLAM_DISTANCE + radius + 1.0)) {
			Vec3 away = enemy.position().subtract(impact);
			boolean reached = away.horizontalDistance() <= radius + enemy.getBbWidth() / 2.0 && Math.abs(away.y) < (since == 0 ? 2.0 : WAVE_HEIGHT);
			if (reached && (since == 0 || enemy.onGround()) && struck.add(enemy)) {
				land(level, enemy, since == 0 ? 1.0F : WAVE_DAMAGE, 0.4, WAVE_LIFT);
			}
		}
	}

	/** Remplace le tir du jeu, qui blessait d'un coup, avant que le rayon n'arrive. */
	private void sonicBeam(ServerLevel level, int since) {
		if (since < 0) {
			beamTarget = null;
			return;
		}
		if (since == 0) {
			struck.clear();
			beamTarget = prey != null && warden.canTargetEntity(prey) && warden.closerThan(prey, BEAM_RANGE, BEAM_HEIGHT) ? prey : null;
			if (beamTarget != null) {
				warden.playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
			}
		}
		if (beamTarget == null) {
			return;
		}
		Vec3 chest = chest();
		Vec3 path = beamTarget.getEyePosition().subtract(chest);
		Vec3 direction = path.normalize();
		double front = 1.0 + since * BEAM_SPEED;
		double previous = since == 0 ? 0.0 : front - BEAM_SPEED;
		for (double distance = previous + 1.0; distance <= Math.min(front, path.length() + BEAM_OVERSHOOT); distance++) {
			Vec3 point = chest.add(direction.scale(distance));
			level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		if (front >= path.length() && struck.add(beamTarget) && warden.canTargetEntity(beamTarget)
			&& beamTarget.hurtServer(level, level.damageSources().sonicBoom(warden), BEAM_DAMAGE)) {
			double resistance = resistance(beamTarget);
			beamTarget.push(direction.x * BEAM_PUSH * resistance, direction.y * BEAM_LIFT * resistance, direction.z * BEAM_PUSH * resistance);
			beamTarget.syncVelocity = true;
		}
	}

	/** La spirale suit son regard : dans le jeu, il fixe les pieds de sa cible alors que le rayon vise ses yeux. */
	private void lookAlongBeam(LivingEntity target) {
		Vec3 path = target.getEyePosition().subtract(chest());
		float yaw = (float) (Mth.atan2(path.z, path.x) * Mth.RAD_TO_DEG) - 90.0F;
		warden.setYHeadRot(Mth.rotateIfNecessary(yaw, warden.yBodyRot, 45.0F));
		warden.setXRot((float) (-Mth.atan2(path.y, path.horizontalDistance()) * Mth.RAD_TO_DEG));
	}

	private Vec3 chest() {
		return warden.position().add(warden.getAttachments().get(EntityAttachment.WARDEN_CHEST, 0, warden.getYRot()));
	}

	private void scream(ServerLevel level) {
		Vec3 mouth = warden.getEyePosition().add(front().scale(0.5));
		for (int i = 0; i < 4; i++) {
			level.sendParticles(new ShriekParticleOption(i * 4), mouth.x, mouth.y, mouth.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		Warden.applyDarknessAround(level, warden.position(), warden, (int) SCREAM_RANGE);
		for (LivingEntity enemy : enemies(level, SCREAM_RANGE)) {
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1), warden);
			Vec3 away = away(enemy).scale(SCREAM_PUSH * resistance(enemy));
			enemy.push(away.x, 0.2 * resistance(enemy), away.z);
			enemy.syncVelocity = true;
		}
	}

	/** Le Warden ressort à côté de sa cible ; le sol gronde avant, ce qui laisse le temps de s'écarter. */
	private void surface(ServerLevel level) {
		LivingEntity target = prey;
		if (target != null && warden.canTargetEntity(target) && warden.closerThan(target, BURROW_RANGE * 1.5)) {
			Vec3 spot = surfacingSpot(level, target);
			if (spot != null) {
				warden.teleportTo(spot.x, spot.y, spot.z);
				face(target, 180.0F);
			}
		}
		begin(WardenMove.SURFACE, target);
	}

	private void burst(ServerLevel level) {
		ring(level, warden.position(), 1.2);
		for (LivingEntity enemy : enemies(level, BURST_RANGE)) {
			land(level, enemy, BURST_DAMAGE, 0.6, 0.5);
		}
	}

	private @Nullable Vec3 surfacingSpot(ServerLevel level, LivingEntity target) {
		RandomSource random = warden.getRandom();
		for (int attempt = 0; attempt < SURFACE_ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double distance = 2.0 + random.nextDouble() * 2.0;
			BlockPos column = BlockPos.containing(target.getX() + Mth.cos(angle) * distance, target.getY(), target.getZ() + Mth.sin(angle) * distance);
			for (int down = 0; down <= 4; down++) {
				BlockPos floor = column.below(down);
				if (!canDigAt(level, floor)) {
					continue;
				}
				Vec3 spot = Vec3.atBottomCenterOf(floor.above());
				var space = warden.getType().getDimensions().makeBoundingBox(spot);
				if (level.noCollision(warden, space) && !level.containsAnyLiquid(space)) {
					return spot;
				}
				break;
			}
		}
		return null;
	}

	private static boolean canDigAt(ServerLevel level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
	}

	/** Un coup porte : dégâts, son, puis recul horizontal et vertical. */
	private void land(ServerLevel level, LivingEntity enemy, float power, double push, double lift) {
		float damage = (float) warden.getAttributeValue(Attributes.ATTACK_DAMAGE) * power;
		warden.playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 10.0F, warden.getVoicePitch());
		if (enemy.hurtServer(level, level.damageSources().mobAttack(warden), damage)) {
			Vec3 away = away(enemy).scale(push * resistance(enemy));
			enemy.push(away.x, lift * resistance(enemy), away.z);
			enemy.syncVelocity = true;
			warden.setLastHurtMob(enemy);
		}
	}

	private void ring(ServerLevel level, Vec3 center, double radius) {
		BlockState ground = level.getBlockState(BlockPos.containing(center).below());
		if (ground.isAir()) {
			return;
		}
		BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
		int points = Mth.ceil(radius * 10.0);
		for (int i = 0; i < points; i++) {
			float angle = Mth.TWO_PI * i / points;
			level.sendParticles(dust, center.x + Mth.cos(angle) * radius, center.y + 0.1, center.z + Mth.sin(angle) * radius, 2, 0.1, 0.1, 0.1, 0.15);
		}
	}

	private void aim(int elapsed, int hit) {
		if (prey != null && elapsed < hit - COMMIT) {
			face(prey, TURN_SPEED);
		}
	}

	private void face(LivingEntity target, float speed) {
		double x = target.getX() - warden.getX();
		double z = target.getZ() - warden.getZ();
		float yaw = Mth.approachDegrees(warden.yBodyRot, (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F, speed);
		warden.setYRot(yaw);
		warden.setYBodyRot(yaw);
		warden.setYHeadRot(yaw);
	}

	private Vec3 front() {
		return Vec3.directionFromRotation(0.0F, warden.yBodyRot);
	}

	private Vec3 away(LivingEntity enemy) {
		return enemy.position().subtract(warden.position()).multiply(1.0, 0.0, 1.0).normalize();
	}

	private static double resistance(LivingEntity enemy) {
		return 1.0 - enemy.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
	}

	/** @param cosine 1 : droit devant ; 0 : tout ce qui n'est pas derrière */
	private boolean isInFront(LivingEntity enemy, double reach, double cosine) {
		return warden.canTargetEntity(enemy) && isWithin(enemy, reach) && away(enemy).dot(front()) >= cosine && warden.hasLineOfSight(enemy);
	}

	private boolean isWithin(LivingEntity enemy, double reach) {
		Vec3 offset = enemy.position().subtract(warden.position());
		return offset.horizontalDistance() - enemy.getBbWidth() / 2.0 <= reach
			&& offset.y < warden.getBbHeight() + 0.5 && offset.y + enemy.getBbHeight() > -0.5;
	}

	private List<LivingEntity> enemies(ServerLevel level, double reach) {
		return level.getEntitiesOfClass(LivingEntity.class, warden.getBoundingBox().inflate(reach),
			enemy -> warden.canTargetEntity(enemy) && isWithin(enemy, reach));
	}
}
