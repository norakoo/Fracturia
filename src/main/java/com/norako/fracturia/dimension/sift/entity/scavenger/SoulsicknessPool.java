package com.norako.fracturia.dimension.sift.entity.scavenger;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.soul.Soulsickness;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** La piscine que laisse un projectile d'âme. Quiconque y met les pieds attrape la Soulsickness, sauf les créatures du Sift. */
public final class SoulsicknessPool extends Entity {
	/** Instant où elle s'est répandue. Un joueur qui arrive plus tard la voit ainsi telle qu'elle est. */
	private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(SoulsicknessPool.class, EntityDataSerializers.LONG);

	public static final float RADIUS = 1.6F;
	public static final int LIFE = 120;
	/** Fin de sa vie, où elle se retire et ne rend plus malade, en ticks. */
	public static final int FADE = 10;

	private static final int SICKEN_INTERVAL = 5;
	private static final int SOUND_INTERVAL = 30;
	/** Jusqu'où elle coule, en blocs, depuis l'endroit de l'explosion. */
	private static final double FALL = 6.0;

	/** Celui qui a lancé le projectile. */
	private @Nullable Entity source;

	public SoulsicknessPool(EntityType<? extends SoulsicknessPool> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** Elle se répand sur le sol le plus proche. S'il n'y en a pas, elle se perd dans le vide. */
	static void spill(ServerLevel level, Vec3 from, @Nullable Entity source) {
		SoulsicknessPool pool = new SoulsicknessPool(FracturiaEntities.SOULSICKNESS_POOL, level);
		BlockHitResult ground = level.clip(new ClipContext(from, from.add(0.0, -FALL, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pool));
		if (ground.getType() == HitResult.Type.BLOCK) {
			pool.source = source;
			pool.setPos(ground.getLocation());
			level.addFreshEntity(pool);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(BORN, level().getGameTime());
	}

	/** Temps écoulé depuis qu'elle s'est répandue, en ticks. */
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
		} else if (age < LIFE - FADE) {
			if (age % SICKEN_INTERVAL == 0) {
				sicken(level);
			}
			if (age % SOUND_INTERVAL == 0) {
				playSound(SoundEvents.FIRE_AMBIENT, 0.8F, 1.4F);
			}
		}
	}

	private void sicken(ServerLevel level) {
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::reaches)) {
			Soulsickness.infect(victim, source == null ? this : source);
		}
	}

	/** Sa boîte est carrée, mais elle est ronde. Un pied sur le bord suffit. */
	private boolean reaches(LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof SiftCreature)
			&& victim.position().subtract(position()).horizontalDistance() <= RADIUS + victim.getBbWidth() / 2.0F;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}
}
