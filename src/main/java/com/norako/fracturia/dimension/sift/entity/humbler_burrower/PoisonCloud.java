package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Le petit nuage que laisse une motte de poison en éclatant. */
public final class PoisonCloud extends Entity {
	private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(PoisonCloud.class, EntityDataSerializers.LONG);

	public static final float RADIUS = 1.6F;
	/** Durée de vie, en ticks, dont le temps qu'il met à s'effacer à la fin. */
	public static final int LIFE = 60;
	public static final int FADE = 14;

	static final int POISON_TICKS = 100;
	private static final int EFFECT_INTERVAL = 5;

	public PoisonCloud(EntityType<? extends PoisonCloud> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void spread(ServerLevel level, Vec3 at) {
		PoisonCloud cloud = new PoisonCloud(FracturiaEntities.POISON_CLOUD, level);
		cloud.setPos(at);
		level.addFreshEntity(cloud);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(BORN, level().getGameTime());
	}

	/** Temps écoulé depuis que la motte a éclaté, en ticks. */
	public long age() {
		return level().getGameTime() - entityData.get(BORN);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		long age = age();
		if (age >= LIFE) {
			discard();
		} else if (age < LIFE - FADE && tickCount % EFFECT_INTERVAL == 0) {
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::reaches)) {
				poison(victim);
			}
		}
	}

	/** Un poison renouvelé sans cesse ne blesserait jamais : on attend qu'il ait presque fini. */
	private void poison(LivingEntity victim) {
		MobEffectInstance current = victim.getEffect(MobEffects.POISON);
		if (current == null || current.endsWithin(POISON_TICKS / 2)) {
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), this);
		}
	}

	/** Sa boîte est carrée, mais il est rond. */
	private boolean reaches(LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof SiftCreature) && victim.isAffectedByPotions()
			&& victim.position().subtract(position()).horizontalDistance() <= RADIUS;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putLong("born", entityData.get(BORN));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(BORN, input.getLongOr("born", level().getGameTime()));
	}
}
