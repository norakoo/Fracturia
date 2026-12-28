package com.norako.fracturia.dimension.sift.entity.scavenger;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.Sculker;
import com.norako.fracturia.dimension.sift.entity.SculkersSpawning;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Scavenger : il flotte loin de sa cible et lui lance deux projectiles d'âme qui la suivent. Si on l'approche, il file en arrière
 * en laissant des images dorées. Le frapper pendant que ses mains s'allument l'étourdit.
 */
public final class Scavenger extends Monster implements GeoEntity, Sculker {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Scavenger.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.7;
	private static final float SIGHT_RANGE = 24.0F;

	/** Soul Projectiles, en ticks : ses mains s'allument, puis la gauche lance, puis la droite. L'animation a deux ticks de retard chez le joueur. */
	private static final int LIGHT_UP = 5;
	public static final int FIRST_SHOT = 22;
	public static final int SECOND_SHOT = 28;
	/** Où est son poing quand il lance, en blocs depuis ses pieds : de côté, en hauteur, devant. */
	private static final Vec3 FIST = new Vec3(0.14, 0.95, 1.08);
	/** Sens du départ : le projectile s'écarte et monte avant de virer vers sa cible. */
	private static final Vec3 LAUNCH = new Vec3(0.95, 0.42, 0.55);

	/** Dodge : chemin parcouru à chaque tick, 5 blocs en tout, après un temps d'élan. */
	private static final int DASH = 2;
	private static final double[] DASH_STEPS = {1.04, 0.9, 0.77, 0.64, 0.52, 0.41, 0.31, 0.21, 0.13, 0.07};
	/** Il laisse une image de lui à ces pas-là. */
	private static final int IMAGE_INTERVAL = 2;
	private static final int LAST_IMAGE = 6;
	/** Il ne saute pas dans un trou plus profond que ça. */
	private static final int MAX_FALL = 3;

	private static final DustParticleOptions GOLD_SPARK = new DustParticleOptions(0xFFCE5C, 1.0F);
	private static final DustParticleOptions CYAN_SPARK = new DustParticleOptions(0x39D2E4, 0.8F);
	/** Il sème une étincelle un tick sur tant, quand il glisse. */
	private static final int WAKE_CHANCE = 3;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN_AGGRESSIVE = RawAnimation.begin().thenLoop("run_aggressive");
	private static final RawAnimation ATTACK = RawAnimation.begin().thenPlayAndHold("attack");
	private static final RawAnimation GLIDING_BACK = RawAnimation.begin().thenPlayAndHold("gliding_back");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 2;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public Scavenger(EntityType<? extends Scavenger> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 24.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	public static boolean checkSpawnRules(EntityType<Scavenger> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || SculkersSpawning.isAtHome(Scavenger.class, level, pos, random));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new ScavengerAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, ScavengerAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 6;
	}

	// ---- Actions

	public ScavengerAction action() {
		return ScavengerAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de son action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	private void begin(ScavengerAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void cast(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(ScavengerAction.CAST);
	}

	void dodge(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(ScavengerAction.DODGE);
	}

	/** Le joueur compte aussi les ticks de l'action, pour ses lumières. */
	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (ACTION.equals(accessor) && level().isClientSide()) {
			actionTicks = 0;
		}
	}

	@Override
	public void aiStep() {
		if (action() != ScavengerAction.NONE && isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level);
			}
		}
		super.aiStep();
		if (level().isClientSide() && walkAnimation.isMoving() && random.nextInt(WAKE_CHANCE) == 0) {
			level().addParticle(CYAN_SPARK, getRandomX(0.4), getY() + 0.15, getRandomZ(0.4), 0.0, 0.0, 0.0);
		}
	}

	private void tickAction(ServerLevel level) {
		switch (action()) {
			case CAST -> tickCast(level);
			case DODGE -> tickDodge(level);
			default -> {
			}
		}
		if (actionTicks >= action().ticks()) {
			begin(ScavengerAction.NONE);
		}
	}

	private void tickCast(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null && actionTicks <= SECOND_SHOT) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == LIGHT_UP) {
			playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.0F, 1.5F);
		} else if (actionTicks == FIRST_SHOT) {
			shoot(level, target, 1);
		} else if (actionTicks == SECOND_SHOT) {
			shoot(level, target, -1);
		}
	}

	/** @param side 1 pour sa main gauche, -1 pour la droite */
	private void shoot(ServerLevel level, LivingEntity target, int side) {
		playSound(SoundEvents.BLAZE_SHOOT, 0.9F, 1.5F);
		SoulProjectile.launch(level, this, position().add(aside(FIST, side)), aside(LAUNCH, side), target);
	}

	/** De son corps vers le monde. @param way de côté, en hauteur, devant */
	private Vec3 aside(Vec3 way, int side) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
		return ahead.scale(way.z).add(ahead.z * side * way.x, way.y, -ahead.x * side * way.x);
	}

	private void tickDodge(ServerLevel level) {
		int step = actionTicks - DASH;
		if (step < 0 || step >= DASH_STEPS.length) {
			return;
		}
		if (step == 0) {
			playSound(SoundEvents.BREEZE_JUMP, 0.9F, 1.6F);
			playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.4F);
		}
		Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-DASH_STEPS[step]);
		if (!hasGround(level, position().add(back))) {
			setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
			return;
		}
		if (step <= LAST_IMAGE && step % IMAGE_INTERVAL == 0) {
			ScavengerAfterimage.leave(level, this, step == 0);
			level.sendParticles(GOLD_SPARK, getX(), getY(0.5), getZ(), 6, 0.4, 0.5, 0.4, 0.0);
		}
		setDeltaMovement(back.x, getDeltaMovement().y, back.z);
	}

	private boolean hasGround(ServerLevel level, Vec3 at) {
		AABB below = getBoundingBox().move(position().vectorTo(at)).expandTowards(0.0, -MAX_FALL, 0.0);
		return !level.noCollision(this, below);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() != null && action() == ScavengerAction.CAST && actionTicks < FIRST_SHOT) {
			begin(ScavengerAction.STUN);
			playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.0F, 1.6F);
		}
		return hurt;
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != ScavengerAction.NONE;
	}

	// ---- Allure et sons

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	private void turnTo(LivingEntity target, float maxTurn) {
		float wanted = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		float yaw = Mth.approachDegrees(yBodyRot, wanted, maxTurn);
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.VEX_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.VEX_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VEX_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.65F;
	}

	/** Il flotte : ses pas ne font aucun bruit. */
	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Scavenger>("main", SMOOTH, Scavenger::animate));
	}

	private static PlayState animate(AnimationTest<Scavenger> test) {
		Scavenger scavenger = test.animatable();
		ScavengerAction action = scavenger.action();
		boolean acting = action == ScavengerAction.CAST || action == ScavengerAction.DODGE;
		test.controller().setTransitionTicks(acting ? SNAPPY : SMOOTH);
		return test.setAndContinue(switch (action) {
			case CAST -> ATTACK;
			case DODGE -> GLIDING_BACK;
			case STUN -> STUN;
			case NONE -> scavenger.locomotion(test);
		});
	}

	private RawAnimation locomotion(AnimationTest<Scavenger> test) {
		if (test.isMoving()) {
			return isAggressive() ? RUN_AGGRESSIVE : WALK;
		}
		return isAggressive() ? IDLE_AGGRESSIVE : IDLE;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
