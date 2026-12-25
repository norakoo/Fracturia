package com.norako.fracturia.dimension.sift.entity.sentinel;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Une feuille lancée par un Sentinel. Elle part dans l'axe où elle poussait, puis vire vers sa cible.
 * Les murs l'arrêtent, et elle ne corrige plus sa route juste avant de toucher.
 */
public final class SentinelDart extends Projectile {
	/** La cible est connue du joueur aussi : il calcule le même virage, sans à-coups. */
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(SentinelDart.class, EntityDataSerializers.INT);
	private static final int NO_TARGET = -1;

	private static final float DAMAGE = 2.0F;
	private static final int LIFETIME = 80;

	/** Vitesse, en blocs par tick, au départ puis une fois lancée. */
	private static final double SLOW = 0.47;
	private static final double FAST = 0.66;
	private static final float SPEED_UP_TICKS = 12.0F;
	/** Virage le plus serré, en degrés par tick, atteint peu à peu. */
	private static final float MAX_TURN = 21.0F;
	private static final float TURN_TICKS = 6.0F;

	/** À cette distance, une fois bien alignée, elle file tout droit. */
	private static final double COMMIT_DISTANCE = 2.0;
	private static final double COMMIT_ANGLE = 20.0 * Mth.DEG_TO_RAD;

	private boolean committed;

	public SentinelDart(EntityType<? extends SentinelDart> type, Level level) {
		super(type, level);
	}

	static void launch(ServerLevel level, Sentinel sentinel, DartSalvo.Dart dart, LivingEntity target) {
		SentinelDart entity = new SentinelDart(FracturiaEntities.SENTINEL_DART, level);
		entity.setOwner(sentinel);
		entity.setPos(dart.position(sentinel));
		entity.setDeltaMovement(dart.direction(sentinel).scale(SLOW));
		entity.faceMovement();
		entity.entityData.set(TARGET, target == null ? NO_TARGET : target.getId());
		level.addFreshEntity(entity);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(TARGET, NO_TARGET);
	}

	@Override
	public void tick() {
		super.tick();
		steer();
		HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
		setPos(position().add(getDeltaMovement()));
		faceMovement();
		if (level().isClientSide()) {
			return;
		}
		if (hit.getType() != HitResult.Type.MISS) {
			setPos(hit.getLocation());
			hitTargetOrDeflectSelf(hit);
		} else if (tickCount >= LIFETIME) {
			discard();
		}
	}

	/** Tourne vers la poitrine de sa cible, sans dépasser son virage le plus serré. */
	private void steer() {
		Vec3 heading = getDeltaMovement().normalize();
		if (!committed && level().getEntity(entityData.get(TARGET)) instanceof LivingEntity target && target.isAlive()) {
			Vec3 way = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(position());
			Vec3 wanted = way.normalize();
			double angle = Math.acos(Mth.clamp(heading.dot(wanted), -1.0, 1.0));
			committed = way.length() < COMMIT_DISTANCE && angle < COMMIT_ANGLE;
			heading = turn(heading, wanted, angle, MAX_TURN * Mth.DEG_TO_RAD * Math.min(1.0F, tickCount / TURN_TICKS));
		}
		setDeltaMovement(heading.scale(Mth.lerp(Math.min(1.0F, tickCount / SPEED_UP_TICKS), SLOW, FAST)));
	}

	private static Vec3 turn(Vec3 from, Vec3 to, double angle, double most) {
		if (angle <= most) {
			return to;
		}
		return from.scale(Math.sin(angle - most)).add(to.scale(Math.sin(most))).normalize();
	}

	private void faceMovement() {
		Vec3 way = getDeltaMovement();
		setYRot((float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
		setXRot((float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity victim) {
			Sentinel sentinel = getOwner() instanceof Sentinel owner ? owner : null;
			boolean hurt = victim.hurtServer(level, damageSources().mobProjectile(this, sentinel), DAMAGE);
			if (!hurt && sentinel != null && isShielded(victim)) {
				sentinel.dartBlocked();
			}
		}
		discard();
	}

	/** Un bouclier levé n'arrête que ce qui vient de face. */
	private boolean isShielded(LivingEntity victim) {
		return victim.isBlocking() && getDeltaMovement().horizontal().dot(Vec3.directionFromRotation(0.0F, victim.getYHeadRot())) < 0.0;
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		playSound(SoundEvents.AZALEA_LEAVES_HIT, 0.8F, 1.4F);
		discard();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}
}
