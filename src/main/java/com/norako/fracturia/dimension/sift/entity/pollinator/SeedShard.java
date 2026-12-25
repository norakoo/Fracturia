package com.norako.fracturia.dimension.sift.entity.pollinator;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un fragment de globe. Il ne vole que quelques blocs et disparaît aussitôt retombé. */
public final class SeedShard extends SeedProjectile {
	private static final float DAMAGE = 2.0F;
	private static final int LIFETIME = 17;

	/** La moitié des fragments vient de la cosse, l'autre des veines. */
	private static final RawAnimation HUSK = RawAnimation.begin().thenPlayAndHold("husk");
	private static final RawAnimation VINE = RawAnimation.begin().thenPlayAndHold("vine");

	public SeedShard(EntityType<? extends SeedShard> type, Level level) {
		super(type, level, DAMAGE);
	}

	@Override
	protected double getDefaultGravity() {
		return 0.06;
	}

	@Override
	public void tick() {
		super.tick();
		if (tickCount >= LIFETIME && !level().isClientSide()) {
			discard();
		}
	}

	@Override
	protected void afterMove(Vec3 movement) {
		if (onGround()) {
			setDeltaMovement(Vec3.ZERO);
		}
	}

	@Override
	protected void afterHit() {
		discard();
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<SeedShard>("main", 0, test -> test.setAndContinue(getId() % 2 == 0 ? HUSK : VINE)));
	}
}
