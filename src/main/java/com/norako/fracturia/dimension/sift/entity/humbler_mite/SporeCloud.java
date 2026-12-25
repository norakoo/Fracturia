package com.norako.fracturia.dimension.sift.entity.humbler_mite;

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

/** Le nuage laissé par l'explosion d'un Humbler Mite. Il affaiblit tout ce qui s'y trouve, puis se dissipe. */
public final class SporeCloud extends Entity {
	/** Instant de l'explosion. Un joueur qui arrive plus tard voit ainsi le nuage tel qu'il est, sans revoir l'explosion. */
	private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(SporeCloud.class, EntityDataSerializers.LONG);

	public static final float RADIUS = 3.0F;
	/** Durée de vie, en ticks, dont le temps qu'il met à s'effacer à la fin. */
	public static final int LIFE = 160;
	public static final int FADE = 22;

	private static final int WEAKNESS_TICKS = 200;
	private static final int EFFECT_INTERVAL = 5;

	public SporeCloud(EntityType<? extends SporeCloud> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(BORN, level().getGameTime());
	}

	/** Temps écoulé depuis l'explosion, en ticks. */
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
			weaken(level);
		}
	}

	private void weaken(ServerLevel level) {
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::reaches)) {
			victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS), this);
		}
	}

	/** Sa boîte est carrée, mais il est rond. */
	private boolean reaches(LivingEntity victim) {
		return victim.isAlive() && victim.isAffectedByPotions() && victim.position().subtract(position()).horizontalDistance() <= RADIUS;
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
