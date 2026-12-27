package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Un projectile du combat contre l'Humbler Imago : un boulet de braise lancé en cloche, ou l'éclair jaune d'une tourelle. */
public final class ImagoBolt extends ThrowableProjectile {
	/** Vrai pour un boulet de braise. */
	private static final EntityDataAccessor<Boolean> EMBER = SynchedEntityData.defineId(ImagoBolt.class, EntityDataSerializers.BOOLEAN);

	public static final double GRAVITY = 0.045;
	private static final int FIRE_TICKS = 60;
	private static final int LIFETIME = 100;

	private float damage;

	public ImagoBolt(EntityType<? extends ImagoBolt> type, Level level) {
		super(type, level);
	}

	/** Un boulet de braise qui retombe exactement sur ce point. */
	static void lob(ServerLevel level, LivingEntity thrower, Vec3 from, Vec3 to, double speed, float damage) {
		Vec3 way = to.subtract(from);
		double flight = Math.max(8.0, way.horizontalDistance() / speed);
		launch(level, thrower, from, way.scale(1.0 / flight).add(0.0, GRAVITY * flight / 2.0, 0.0), damage, true);
	}

	/** Un éclair qui file tout droit. */
	static void shoot(ServerLevel level, LivingEntity thrower, Vec3 from, Vec3 to, double speed, float damage) {
		launch(level, thrower, from, to.subtract(from).normalize().scale(speed), damage, false);
	}

	private static void launch(ServerLevel level, LivingEntity thrower, Vec3 from, Vec3 velocity, float damage, boolean ember) {
		ImagoBolt bolt = new ImagoBolt(FracturiaEntities.IMAGO_BOLT, level);
		bolt.setOwner(thrower);
		bolt.setPos(from);
		bolt.setDeltaMovement(velocity);
		bolt.damage = damage;
		bolt.entityData.set(EMBER, ember);
		level.addFreshEntity(bolt);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(EMBER, false);
	}

	public boolean isEmber() {
		return entityData.get(EMBER);
	}

	@Override
	protected double getDefaultGravity() {
		return isEmber() ? GRAVITY : 0.0;
	}

	@Override
	protected float getAirDrag() {
		return 1.0F;
	}

	@Override
	public void tick() {
		super.tick();
		if (tickCount > LIFETIME && !level().isClientSide()) {
			discard();
		}
	}

	/** Il traverse les créatures du Sift, et le corps de l'Imago. */
	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature) && !(entity instanceof ImagoPart);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		LivingEntity thrower = getOwner() instanceof LivingEntity owner ? owner : null;
		if (level() instanceof ServerLevel level && hit.getEntity().hurtServer(level, damageSources().mobProjectile(this, thrower), damage) && isEmber()) {
			hit.getEntity().igniteForTicks(FIRE_TICKS);
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (!level().isClientSide()) {
			if (isEmber()) {
				playSound(SoundEvents.MACE_SMASH_GROUND, 1.5F, 0.9F);
			} else {
				playSound(SoundEvents.TURTLE_EGG_CRACK, 0.8F, 1.6F);
			}
			discard();
		}
	}

}
