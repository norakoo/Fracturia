package com.norako.fracturia.entity.projectile;

import com.norako.fracturia.registry.FracturiaEffects;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Toile tirée par une araignée corrompue : elle fixe sa cible sur place. Un bouclier l'arrête. */
public class CorruptedWeb extends ThrowableItemProjectile {
	private static final float DAMAGE = 1.0f;
	/** Durée pendant laquelle la cible reste sur place (3 secondes). */
	private static final int WEBBED_TICKS = 60;

	public CorruptedWeb(EntityType<? extends CorruptedWeb> type, Level level) {
		super(type, level);
	}

	public CorruptedWeb(Level level, LivingEntity owner) {
		super(FracturiaEntities.CORRUPTED_WEB, owner, level, new ItemStack(Items.COBWEB));
	}

	@Override
	protected Item getDefaultItem() {
		return Items.COBWEB;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.level().addParticle(ParticleTypes.SCULK_SOUL, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (this.level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target
				&& this.getOwner() instanceof LivingEntity owner
				&& target.hurtServer(level, this.damageSources().mobProjectile(this, owner), DAMAGE)) {
			target.addEffect(new MobEffectInstance(FracturiaEffects.WEBBED, WEBBED_TICKS), owner);
			// La toile arrête la cible net, sans la repousser.
			target.setDeltaMovement(Vec3.ZERO);
			target.syncVelocity = true;
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()),
				this.getX(), this.getY(), this.getZ(), 12, 0.2, 0.2, 0.2, 0.05);
			this.playSound(SoundEvents.COBWEB_PLACE, 1.0f, 0.8f);
			this.discard();
		}
	}
}
