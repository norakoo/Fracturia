package com.norako.fracturia.dimension.sift.entity.echo_golem;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Echo Golem du rituel : il sort du sol, danse pendant que l'autel s'allume, puis repart.
 * Il suit toujours le même scénario : on ne peut ni le blesser ni le pousser, et il n'est pas sauvegardé.
 */
public final class EchoGolem extends Entity implements GeoEntity {
	/** Durées des animations « appear », « dance » et « leave ». */
	public static final int APPEAR_TICKS = 40;
	public static final int DANCE_TICKS = 160;
	private static final int LEAVE_TICKS = 40;
	/** Moments où il traverse le sol. */
	private static final int RISING_TICKS = 25;
	private static final int SINKING_START = APPEAR_TICKS + DANCE_TICKS + 20;

	private static final RawAnimation SHOW = RawAnimation.begin().thenPlay("appear").thenPlay("dance").thenPlayAndHold("leave");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public EchoGolem(EntityType<? extends EchoGolem> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			boolean crossingGround = tickCount <= RISING_TICKS || tickCount >= SINKING_START;
			if (crossingGround && tickCount % 2 == 0) {
				level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.1, getZ(), 4, 0.6, 0.1, 0.6, 0.03);
			}
			if (tickCount == 1 || tickCount == SINKING_START) {
				level.playSound(null, blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.NEUTRAL, 2.0F, 0.7F);
			}
			if (tickCount >= APPEAR_TICKS + DANCE_TICKS + LEAVE_TICKS) {
				discard();
			}
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<EchoGolem>("show", 0, test -> test.setAndContinue(SHOW)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
