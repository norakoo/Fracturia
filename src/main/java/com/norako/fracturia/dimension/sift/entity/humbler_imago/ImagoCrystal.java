package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Un cristal de feu que Myriad Stomps fait sortir du sol. Peu après, il éclate en une petite onde de feu. */
public final class ImagoCrystal extends Entity implements GeoEntity {
	private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(ImagoCrystal.class, EntityDataSerializers.INT);

	/** Il tremble pendant ce temps avant d'éclater. */
	private static final int CHARGE = 16;
	private static final double WAVE_SPEED = 0.46;
	private static final double WAVE_RADIUS = 5.0;
	private static final double WAVE_HEIGHT = 0.9;

	private static final RawAnimation GROW = RawAnimation.begin().thenPlayAndHold("grow");
	private static final RawAnimation SHAKE = RawAnimation.begin().thenLoop("charge");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private HumblerImago source;

	public ImagoCrystal(EntityType<? extends ImagoCrystal> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** @param fuse temps avant qu'il éclate, en ticks */
	static void grow(ServerLevel level, HumblerImago source, Vec3 at, int fuse) {
		ImagoCrystal crystal = new ImagoCrystal(FracturiaEntities.IMAGO_CRYSTAL, level);
		crystal.source = source;
		crystal.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
		crystal.entityData.set(FUSE, fuse);
		level.addFreshEntity(crystal);
		crystal.playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 2.0F, 0.6F);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(FUSE, 40);
	}

	/** De 0 à 1 : à quel point il est près d'éclater. */
	public float charge(float partialTick) {
		return Math.clamp((tickCount + partialTick - entityData.get(FUSE) + CHARGE) / CHARGE, 0.0F, 1.0F);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (source == null || !source.isAlive()) {
			discard();
		} else if (tickCount >= entityData.get(FUSE)) {
			playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.5F, 0.6F);
			playSound(SoundEvents.FIRECHARGE_USE, 1.5F, 0.9F);
			level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.8, getZ(), 8, 0.3, 0.4, 0.3, 0.0);
			FireWave.spread(level, source, position(), WAVE_SPEED, WAVE_RADIUS, WAVE_HEIGHT);
			discard();
		}
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 96.0 * 96.0;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<ImagoCrystal>("main", 0, test -> test.setAndContinue(test.animatable().charge(0.0F) > 0.0F ? SHAKE : GROW)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
