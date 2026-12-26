package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Une motte de terre empoisonnée, lancée par un Humbler Burrower. Elle éclate en un petit nuage. */
public final class PoisonClod extends ThrowableProjectile {
	public static final double GRAVITY = 0.05;
	private static final float DAMAGE = 4.0F;

	public PoisonClod(EntityType<? extends PoisonClod> type, Level level) {
		super(type, level);
	}

	/** @param flight durée du vol, en ticks : elle retombe à cet instant exactement sur sa cible */
	static void launch(ServerLevel level, LivingEntity thrower, Vec3 from, Vec3 to, int flight) {
		PoisonClod clod = new PoisonClod(FracturiaEntities.POISON_CLOD, level);
		clod.setOwner(thrower);
		clod.setPos(from);
		Vec3 way = to.subtract(from).scale(1.0 / flight);
		clod.setDeltaMovement(way.add(0.0, GRAVITY * flight / 2.0, 0.0));
		level.addFreshEntity(clod);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	/** L'air ne la freine pas : elle tombe ainsi exactement où il a visé. */
	@Override
	protected float getAirDrag() {
		return 1.0F;
	}

	/** Elle traverse les créatures du Sift. */
	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		LivingEntity thrower = getOwner() instanceof LivingEntity owner ? owner : null;
		if (level() instanceof ServerLevel level
			&& hit.getEntity().hurtServer(level, damageSources().mobProjectile(this, thrower), DAMAGE)
			&& hit.getEntity() instanceof LivingEntity victim) {
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, PoisonCloud.POISON_TICKS), this);
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (level() instanceof ServerLevel level) {
			playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.5F, 0.7F);
			playSound(SoundEvents.SLIME_BLOCK_BREAK, 1.0F, 0.6F);
			PoisonCloud.spread(level, hit instanceof EntityHitResult victim ? victim.getEntity().position() : hit.getLocation());
			discard();
		}
	}
}
