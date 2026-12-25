package com.norako.fracturia.dimension.sift.entity.humbler_grub;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** La boule d'acide crachée par un Humbler Grub. Elle vole en cloche, empoisonne, et laisse une flaque là où elle tombe. */
public final class AcidSpit extends ThrowableProjectile {
	public static final double GRAVITY = 0.04;
	private static final float DAMAGE = 3.0F;
	private static final int POISON_TICKS = 80;

	public AcidSpit(EntityType<? extends AcidSpit> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	/** L'air ne la freine pas : elle tombe ainsi exactement où le Grub a visé. */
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
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), this);
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (level() instanceof ServerLevel level) {
			playSound(SoundEvents.SLIME_BLOCK_BREAK, 1.5F, 0.7F);
			playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.4F, 1.4F);
			AcidPuddle.spill(level, splashPoint(hit), getOwner());
			discard();
		}
	}

	/** D'où l'acide coule : à l'extérieur du bloc touché, ou au milieu de celui qu'elle a touché. */
	private static Vec3 splashPoint(HitResult hit) {
		if (hit instanceof BlockHitResult block) {
			return block.getLocation().add(block.getDirection().getUnitVec3().scale(0.1));
		}
		return hit instanceof EntityHitResult victim ? victim.getEntity().position().add(0.0, 0.5, 0.0) : hit.getLocation();
	}
}
