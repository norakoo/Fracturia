package com.norako.fracturia.dimension.sift.entity.pollinator;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Le globe craché par un Pollinator. Il rebondit, enfle, et éclate en fragments trois secondes après le tir. */
public final class SeedGlobe extends SeedProjectile {
	static final double GRAVITY = 0.05;
	private static final int FUSE = 60;
	private static final float DAMAGE = 4.0F;
	private static final int SHARDS = 14;

	/** Moment, en secondes, où il commence à palpiter, puis durée jusqu'à l'explosion. */
	private static final float PULSE_START = 1.7F;
	private static final float PULSE_LENGTH = 1.3F;

	private static final RawAnimation FUSE_BURNING = RawAnimation.begin().thenPlayAndHold("fuse");
	private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("roll");
	private static final RawAnimation REST = RawAnimation.begin().thenLoop("rest");

	private int age;

	public SeedGlobe(EntityType<? extends SeedGlobe> type, Level level) {
		super(type, level, DAMAGE);
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	@Override
	public void tick() {
		super.tick();
		if (++age >= FUSE && level() instanceof ServerLevel level) {
			burst(level);
		}
	}

	/** Il perd de l'élan à chaque rebond, et finit par rester où il est. */
	@Override
	protected void afterMove(Vec3 movement) {
		Vec3 after = getDeltaMovement();
		if (verticalCollisionBelow) {
			boolean bounces = movement.y < -0.2;
			setDeltaMovement(after.x * 0.5, bounces ? movement.y * -0.35 : 0.0, after.z * 0.5);
			if (bounces) {
				playSound(SoundEvents.SLIME_BLOCK_FALL, 0.8F, 0.9F);
			}
		}
	}

	/** Il tombe aux pieds de celui qu'il a touché. */
	@Override
	protected void afterHit() {
		setDeltaMovement(getDeltaMovement().multiply(-0.1, 0.0, -0.1));
		needsSync = true;
		playSound(SoundEvents.SLIME_BLOCK_HIT, 1.0F, 0.8F);
	}

	private void burst(ServerLevel level) {
		playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.5F, 0.7F);
		playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1.5F, 0.8F);
		for (int i = 0; i < SHARDS; i++) {
			SeedShard shard = new SeedShard(FracturiaEntities.SEED_SHARD, level);
			shard.setOwner(getOwner());
			shard.setPos(position().add(0.0, getBbHeight() / 2.0, 0.0));
			shard.setDeltaMovement(scatter(i));
			level.addFreshEntity(shard);
		}
		discard();
	}

	/** Les fragments partent tout autour, les uns presque à plat, les autres vers le haut. */
	private Vec3 scatter(int index) {
		double angle = Mth.TWO_PI * index / SHARDS + random.nextDouble() * 0.3;
		double lift = Mth.lerp(random.nextDouble(), 0.25, 1.0);
		double spread = 1.1 - lift * 0.5;
		return new Vec3(Math.cos(angle) * spread, lift, Math.sin(angle) * spread).scale(Mth.lerp(random.nextDouble(), 0.24, 0.39));
	}

	/** De 0 à 1 : à quel point il blanchit, de plus en plus vite avant d'éclater. */
	public float flash(float partialTick) {
		float progress = ((age + partialTick) / 20.0F - PULSE_START) / PULSE_LENGTH;
		if (progress > 0.92F) {
			return 0.6F;
		}
		boolean lit = progress > 0.25F && Mth.sin(Mth.TWO_PI * (1.6F * progress + 3.2F * progress * progress)) > 0.35F;
		return lit ? 0.4F * progress : 0.0F;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("age", age);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		age = input.getIntOr("age", 0);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<SeedGlobe>("fuse", 0, test -> test.setAndContinue(FUSE_BURNING)));
		controllers.add(new AnimationController<SeedGlobe>("roll", 3, test -> test.setAndContinue(onGround() ? REST : ROLL)));
	}
}
