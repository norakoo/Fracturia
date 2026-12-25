package com.norako.fracturia.dimension.sift.entity.humbler_grub;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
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

/** La flaque fluorescente d'un Humbler Grub. Elle brûle ceux qui marchent dedans, clignote, puis explose. */
public final class AcidPuddle extends Entity {
	/** Instant où elle s'est répandue. Un joueur qui arrive plus tard la voit ainsi telle qu'elle est. */
	private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(AcidPuddle.class, EntityDataSerializers.LONG);
	private static final ResourceKey<DamageType> ACID = ResourceKey.create(Registries.DAMAGE_TYPE, Fracturia.id("acid"));

	public static final float RADIUS = 1.25F;
	/** Temps avant l'explosion, puis temps que celle-ci met à se dissiper, en ticks. */
	public static final int FUSE = 54;
	public static final int BLAST = 19;

	private static final float BURN_DAMAGE = 1.0F;
	private static final int BURN_INTERVAL = 10;
	/** Jusqu'où l'acide coule, en blocs, depuis l'endroit touché. */
	private static final double FALL = 12.0;

	/** Celui qui l'a crachée, pour savoir qui a tué. Oublié si le monde est rechargé entre-temps. */
	private @Nullable Entity spitter;
	private boolean exploded;

	public AcidPuddle(EntityType<? extends AcidPuddle> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** L'acide coule jusqu'au sol le plus proche. S'il n'y en a pas, il se perd dans le vide. */
	static void spill(ServerLevel level, Vec3 from, @Nullable Entity spitter) {
		AcidPuddle puddle = new AcidPuddle(FracturiaEntities.ACID_PUDDLE, level);
		BlockHitResult ground = level.clip(new ClipContext(from, from.add(0.0, -FALL, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, puddle));
		if (ground.getType() == HitResult.Type.BLOCK) {
			puddle.spitter = spitter;
			puddle.setPos(ground.getLocation());
			level.addFreshEntity(puddle);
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
		if (age >= FUSE + BLAST) {
			discard();
		} else if (age >= FUSE) {
			explode(level);
		} else if (age > 0 && age % BURN_INTERVAL == 0 && age <= FUSE - BURN_INTERVAL) {
			burn(level);
		}
	}

	private void burn(ServerLevel level) {
		playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 0.6F);
		DamageSource acid = level.damageSources().source(ACID, this, spitter);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::reaches)) {
			victim.hurtServer(level, acid, BURN_DAMAGE);
		}
	}

	/** Sa boîte est carrée, mais elle est ronde. Un pied sur le bord suffit. */
	private boolean reaches(LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof SiftCreature)
			&& victim.position().subtract(position()).horizontalDistance() <= RADIUS + victim.getBbWidth() / 2.0F;
	}

	private void explode(ServerLevel level) {
		if (exploded) {
			return;
		}
		exploded = true;
		Vec3 center = position().add(0.0, 0.3, 0.0);
		level.explode(this, level.damageSources().explosion(this, spitter), new AcidBlast(), center.x, center.y, center.z, AcidBlast.POWER, false,
			Level.ExplosionInteraction.NONE, ParticleTypes.ITEM_SLIME, ParticleTypes.ITEM_SLIME, WeightedList.of(), SoundEvents.GENERIC_EXPLODE);
		playSound(SoundEvents.SLIME_BLOCK_BREAK, 2.0F, 0.5F);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putLong("born", entityData.get(BORN));
		output.putBoolean("exploded", exploded);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(BORN, input.getLongOr("born", level().getGameTime()));
		exploded = input.getBooleanOr("exploded", false);
	}
}
