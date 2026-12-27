package com.norako.fracturia.dimension.sift.entity.trapper;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Une image rose que le Trapper laisse derrière lui en s'enfuyant. Elle s'efface, et ne touche à rien. */
public final class TrapperAfterimage extends Entity implements GeoEntity {
	/** Le joueur voit le Trapper avec un peu de retard : son image l'attend pour ne pas apparaître devant lui. */
	private static final int WAIT = 3;
	private static final int LIFE = 13;
	private static final float ALPHA = 0.55F;

	private static final RawAnimation AFTERIMAGE = RawAnimation.begin().thenLoop("afterimage");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public TrapperAfterimage(EntityType<? extends TrapperAfterimage> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void leave(ServerLevel level, Trapper trapper) {
		TrapperAfterimage image = new TrapperAfterimage(FracturiaEntities.TRAPPER_AFTERIMAGE, level);
		image.snapTo(trapper.getX(), trapper.getY(), trapper.getZ(), trapper.yBodyRot, 0.0F);
		level.addFreshEntity(image);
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
		controllers.add(new AnimationController<TrapperAfterimage>("main", 0, test -> test.setAndContinue(AFTERIMAGE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
