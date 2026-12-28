package com.norako.fracturia.dimension.sift.entity.scavenger;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Une image dorée que le Scavenger laisse derrière lui en s'enfuyant. Elle s'efface, et ne touche à rien. */
public final class ScavengerAfterimage extends Entity implements GeoEntity {
	/** Le joueur voit le Scavenger avec un peu de retard : son image l'attend pour ne pas apparaître devant lui. */
	private static final int WAIT = 3;
	private static final int LIFE = 16;
	private static final float RING = 7.0F;
	private static final float ALPHA = 0.55F;

	/** Vrai pour la première, d'où part un anneau d'or. */
	private static final EntityDataAccessor<Boolean> FIRST = SynchedEntityData.defineId(ScavengerAfterimage.class, EntityDataSerializers.BOOLEAN);

	private static final RawAnimation AFTERIMAGE = RawAnimation.begin().thenLoop("afterimage");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public ScavengerAfterimage(EntityType<? extends ScavengerAfterimage> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void leave(ServerLevel level, Scavenger scavenger, boolean first) {
		ScavengerAfterimage image = new ScavengerAfterimage(FracturiaEntities.SCAVENGER_AFTERIMAGE, level);
		image.snapTo(scavenger.getX(), scavenger.getY(), scavenger.getZ(), scavenger.yBodyRot, 0.0F);
		image.entityData.set(FIRST, first);
		level.addFreshEntity(image);
	}

	/** L'avancée de son anneau, de 0 à 1. Hors de là, il n'y en a pas. */
	public float ring(float partialTick) {
		return entityData.get(FIRST) ? (tickCount + partialTick - WAIT) / RING : -1.0F;
	}

	/** Son opacité, de 0 à 1. */
	public float alpha(float partialTick) {
		float age = (tickCount + partialTick - WAIT) / LIFE;
		return age < 0.0F || age > 1.0F ? 0.0F : ALPHA * (1.0F - age * age);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount > WAIT + LIFE) {
			discard();
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(FIRST, false);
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
		controllers.add(new AnimationController<ScavengerAfterimage>("main", 0, test -> test.setAndContinue(AFTERIMAGE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
