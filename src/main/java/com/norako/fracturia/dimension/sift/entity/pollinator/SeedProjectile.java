package com.norako.fracturia.dimension.sift.entity.pollinator;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ce qui sort de la gueule d'un Pollinator : ça vole en cloche, ça blesse une fois, et ça épargne les créatures du Sift. */
abstract class SeedProjectile extends Projectile implements GeoEntity {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final float damage;
	private boolean spent;

	SeedProjectile(EntityType<? extends SeedProjectile> type, Level level, float damage) {
		super(type, level);
		this.damage = damage;
	}

	/** Appelé après chaque déplacement, avec la vitesse d'avant le choc s'il y en a eu un. */
	protected abstract void afterMove(Vec3 movement);

	/** Il vient de toucher quelqu'un en vol. */
	protected abstract void afterHit();

	@Override
	public void tick() {
		super.tick();
		applyGravity();
		Vec3 movement = getDeltaMovement();
		if (level() instanceof ServerLevel level && !spent && !onGround()) {
			hitSomeone(level, movement);
		}
		move(MoverType.SELF, getDeltaMovement());
		afterMove(movement);
	}

	private void hitSomeone(ServerLevel level, Vec3 movement) {
		AABB path = getBoundingBox().expandTowards(movement);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, path, this::canHitEntity)) {
			LivingEntity thrower = getOwner() instanceof LivingEntity owner ? owner : null;
			spent = true;
			victim.hurtServer(level, damageSources().mobProjectile(this, thrower), damage);
			afterHit();
			return;
		}
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
