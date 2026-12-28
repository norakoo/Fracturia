package com.norako.fracturia.dimension.sift.entity.scavenger;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Un projectile d'âme du Scavenger. Il vire vers l'endroit où sa cible se dirige, mais ne corrige plus sa route une fois tout près :
 * on l'évite en changeant de direction au dernier moment.
 * Là où il touche, il explose et laisse une piscine de Soulsickness.
 */
public final class SoulProjectile extends Projectile {
	/** La cible est connue du joueur aussi : il calcule le même virage, sans à-coups. */
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(SoulProjectile.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(SoulProjectile.class, EntityDataSerializers.BOOLEAN);
	private static final int NO_TARGET = -1;

	/** En blocs par tick. */
	private static final double SPEED = 0.4;
	/** Virage le plus serré, en degrés par tick, atteint peu à peu. */
	private static final float MAX_TURN = 16.0F;
	private static final float TURN_TICKS = 12.0F;
	/** À cette distance, il ne corrige plus sa route. */
	private static final double COMMIT_DISTANCE = 3.5;
	/** Il anticipe le chemin de sa cible sur ce nombre de ticks au plus. */
	private static final double MAX_LEAD = 10.0;
	private static final int LIFETIME = 80;

	private static final float DAMAGE = 4.0F;
	private static final int STOLEN_SOULS = 5;
	private static final double BLAST_RADIUS = 1.5;
	/** Temps que son explosion met à se dissiper, en ticks. */
	public static final int BLAST = 14;

	private static final int TRAIL = 14;

	/** Ses dernières positions, de la plus récente à la plus ancienne. Seul le joueur s'en sert, pour dessiner sa traînée. */
	private final Deque<Vec3> trail = new ArrayDeque<>();
	private boolean committed;
	private int burstTicks;

	public SoulProjectile(EntityType<? extends SoulProjectile> type, Level level) {
		super(type, level);
	}

	static void launch(ServerLevel level, Scavenger scavenger, Vec3 from, Vec3 way, @Nullable LivingEntity target) {
		SoulProjectile projectile = new SoulProjectile(FracturiaEntities.SOUL_PROJECTILE, level);
		projectile.setOwner(scavenger);
		projectile.setPos(from);
		projectile.setDeltaMovement(way.normalize().scale(SPEED));
		projectile.entityData.set(TARGET, target == null ? NO_TARGET : target.getId());
		level.addFreshEntity(projectile);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(TARGET, NO_TARGET);
		entityData.define(BURST, false);
	}

	public boolean hasBurst() {
		return entityData.get(BURST);
	}

	/** Temps écoulé depuis son explosion, en ticks. */
	public float burstTime(float partialTick) {
		return burstTicks + partialTick;
	}

	public Iterable<Vec3> trail() {
		return trail;
	}

	@Override
	public void tick() {
		super.tick();
		if (hasBurst()) {
			trail.clear();
			if (++burstTicks > BLAST && !level().isClientSide()) {
				discard();
			}
			return;
		}
		if (level().isClientSide()) {
			trail.addFirst(position());
			if (trail.size() > TRAIL) {
				trail.removeLast();
			}
		}
		steer();
		HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
		if (level() instanceof ServerLevel level && (hit.getType() != HitResult.Type.MISS || tickCount >= LIFETIME)) {
			burst(level, hit.getLocation());
		} else {
			setPos(position().add(getDeltaMovement()));
		}
	}

	private void steer() {
		if (committed || !(level().getEntity(entityData.get(TARGET)) instanceof LivingEntity target) || !target.isAlive()) {
			return;
		}
		Vec3 heading = getDeltaMovement().normalize();
		Vec3 way = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(position());
		// Il vise là où sa cible sera quand il arrivera, si elle continue tout droit. Le recul d'un coup, lui, s'arrête vite
		double lead = target.hurtTime > 0 ? 0.0 : Math.min(way.length() / SPEED, MAX_LEAD);
		Vec3 ahead = target.getKnownMovement().multiply(lead, 0.0, lead);
		Vec3 wanted = way.add(ahead).normalize();
		double angle = Math.acos(Mth.clamp(heading.dot(wanted), -1.0, 1.0));
		committed = way.length() < COMMIT_DISTANCE;
		double most = MAX_TURN * Mth.DEG_TO_RAD * Math.min(1.0F, tickCount / TURN_TICKS);
		if (angle > most) {
			wanted = heading.scale(Math.sin(angle - most)).add(wanted.scale(Math.sin(most))).normalize();
		}
		setDeltaMovement(wanted.scale(SPEED));
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature);
	}

	private void burst(ServerLevel level, Vec3 at) {
		// Un peu en retrait de ce qu'il touche, pour ne pas exploser dans un mur
		Vec3 center = at.subtract(getDeltaMovement().normalize().scale(0.1));
		setPos(center);
		setDeltaMovement(Vec3.ZERO);
		entityData.set(BURST, true);
		playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.7F);
		playSound(SoundEvents.SOUL_ESCAPE.value(), 2.5F, 0.8F);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(BLAST_RADIUS), victim -> reaches(level, victim))) {
			hurt(level, victim);
		}
		SoulsicknessPool.spill(level, center, getOwner());
	}

	private boolean reaches(ServerLevel level, LivingEntity victim) {
		if (victim instanceof SiftCreature || !victim.isAlive() || victim.isSpectator() || victim.getBoundingBox().distanceToSqr(position()) > BLAST_RADIUS * BLAST_RADIUS) {
			return false;
		}
		Vec3 chest = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0);
		return level.clip(new ClipContext(position(), chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	private void hurt(ServerLevel level, LivingEntity victim) {
		LivingEntity thrower = getOwner() instanceof LivingEntity owner ? owner : null;
		if (thrower != null && victim.getLastHurtByMob() == thrower) {
			// Sinon, la protection qui suit le premier projectile annulerait toujours le second
			victim.damageCooldownTime = 0;
		}
		if (victim.hurtServer(level, damageSources().mobProjectile(this, thrower), DAMAGE) && victim instanceof ServerPlayer player && Souls.remove(player, STOLEN_SOULS) > 0) {
			level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(0.8), player.getZ(), STOLEN_SOULS, 0.3, 0.4, 0.3, 0.05);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}
}
