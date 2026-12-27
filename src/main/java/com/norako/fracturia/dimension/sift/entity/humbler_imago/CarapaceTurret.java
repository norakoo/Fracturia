package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.Humbler;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Une carapace que l'Humbler Imago fait sortir de terre : elle ne bouge pas et tire des éclairs jaunes sur les joueurs. */
public final class CarapaceTurret extends Monster implements GeoEntity, Humbler {
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(CarapaceTurret.class, EntityDataSerializers.INT);
	private static final int EMERGING = 0;
	private static final int WATCHING = 1;
	private static final int LEAVING = 2;

	/** Son modèle est à la même échelle que celui de l'Imago. */
	public static final float SCALE = HumblerImago.SCALE;

	private static final double RANGE = 46.0;
	private static final float DAMAGE = 3.0F;
	private static final double BOLT_SPEED = 0.95;
	private static final int EMERGE_TICKS = 18;
	private static final int SHOT_INTERVAL = 50;
	private static final int LIFETIME = 500;
	private static final int LEAVE_TICKS = 12;
	private static final int DEATH_TICKS = 15;
	private static final double MUZZLE_HEIGHT = 0.9;
	private static final double MUZZLE_AHEAD = 1.35;

	private static final RawAnimation EMERGE = RawAnimation.begin().thenPlay("emerge").thenLoop("idle");
	private static final RawAnimation BURROW = RawAnimation.begin().thenPlayAndHold("burrow");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	private static final RawAnimation SHOOT = RawAnimation.begin().thenPlay("shoot");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int leavingTicks;
	private int nextShot;

	public CarapaceTurret(EntityType<? extends CarapaceTurret> type, Level level) {
		super(type, level);
		xpReward = 3;
		nextShot = EMERGE_TICKS + 10 + random.nextInt(SHOT_INTERVAL);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 15.0)
			.add(Attributes.MOVEMENT_SPEED, 0.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	static void raise(ServerLevel level, Vec3 at, HumblerImago imago) {
		CarapaceTurret turret = new CarapaceTurret(FracturiaEntities.CARAPACE_TURRET, level);
		Vec3 way = imago.position().subtract(at);
		turret.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 0.0F);
		turret.setPersistenceRequired();
		level.addFreshEntity(turret);
		turret.playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(STATE, EMERGING);
	}

	/** Ce n'est qu'une carapace vide. */
	@Override
	public int souls() {
		return 0;
	}

	/** Elle rentre sous terre. */
	void burrow() {
		entityData.set(STATE, LEAVING);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickTurret(level);
		}
		super.aiStep();
	}

	private void tickTurret(ServerLevel level) {
		if (entityData.get(STATE) == LEAVING) {
			if (++leavingTicks > LEAVE_TICKS) {
				discard();
			}
			return;
		}
		if (tickCount == EMERGE_TICKS) {
			entityData.set(STATE, WATCHING);
		} else if (tickCount > LIFETIME) {
			burrow();
		}
		Player target = level.getNearestPlayer(getX(), getY(), getZ(), RANGE, entity -> entity instanceof Player player && canAttack(player) && !player.isCreative() && !player.isSpectator());
		if (target == null || tickCount < EMERGE_TICKS) {
			return;
		}
		Vec3 way = target.position().subtract(position());
		setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 9.0F));
		if (tickCount >= nextShot && hasLineOfSight(target)) {
			nextShot = tickCount + SHOT_INTERVAL;
			shoot(level, target);
		}
	}

	private void shoot(ServerLevel level, Player target) {
		Vec3 muzzle = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(MUZZLE_AHEAD)).add(0.0, MUZZLE_HEIGHT, 0.0);
		ImagoBolt.shoot(level, this, muzzle, target.position().add(0.0, target.getBbHeight() * 0.55, 0.0), BOLT_SPEED, DAMAGE);
		triggerAnim("shoot", "shoot");
		playSound(SoundEvents.SHULKER_SHOOT, 1.6F, 1.3F);
	}

	/** Elle ne pivote que pour viser. */
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
				yBodyRot = getYRot();
				yHeadRot = getYRot();
			}
		};
	}

	@Override
	protected boolean isImmobile() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void push(Entity entity) {
	}

	@Override
	protected void tickDeath() {
		if (++deathTime >= DEATH_TICKS && !level().isClientSide()) {
			remove(RemovalReason.KILLED);
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.TURTLE_EGG_CRACK;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.TURTLE_EGG_BREAK;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.6F;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<CarapaceTurret>("main", 0, test -> {
			CarapaceTurret turret = test.animatable();
			return test.setAndContinue(turret.isDeadOrDying() ? DEATH : turret.entityData.get(STATE) == LEAVING ? BURROW : EMERGE);
		}));
		controllers.add(new AnimationController<CarapaceTurret>("shoot", 0, test -> PlayState.STOP).triggerableAnim("shoot", SHOOT));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
