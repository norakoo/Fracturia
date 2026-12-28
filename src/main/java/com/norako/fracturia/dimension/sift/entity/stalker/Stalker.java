package com.norako.fracturia.dimension.sift.entity.stalker;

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
import net.minecraft.core.particles.ParticleTypes;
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

import java.util.HashSet;
import java.util.Set;

/**
 * Stalker : le plus rapide des Sculkers, avec de longues griffes. De près, il frappe avec chacune, tourne sur place puis se jette
 * en avant ; de loin, il fonce tout droit en laissant des images spectrales. Un bouclier ou un mur sur sa route l'étourdit.
 */
public final class Stalker extends Monster implements GeoEntity, Sculker {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Stalker.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.65;
	private static final float SIGHT_RANGE = 24.0F;

	/** Attack Combo, en ticks : une griffe, l'autre, deux tours sur place, puis il s'élance. */
	private static final int FIRST_SLASH = 8;
	private static final int SECOND_SLASH = 14;
	private static final int SPIN = 18;
	private static final int SPIN_END = 30;
	private static final int LUNGE = 33;
	/** Il avance d'un petit pas pendant les ticks qui précèdent chaque coup. */
	private static final int STEP_TICKS = 3;
	private static final double STEP = 0.15;
	private static final double STEP_STOP = 1.6;
	/** Dès ce moment, il ne tourne plus vers sa cible : elle peut s'écarter de sa course. */
	private static final int LUNGE_AIMED = 27;
	/** Chemin parcouru à chaque tick : 3,5 blocs en tout. */
	private static final double[] LUNGE_STEPS = {0.9, 0.78, 0.64, 0.5, 0.37, 0.22, 0.09};
	private static final float LUNGE_DAMAGE = 6.0F;

	/** Dash, en ticks : il vise, puis fonce sur 6,5 blocs. */
	private static final int DASH_AIMED = 6;
	private static final int DASH = 10;
	private static final double[] DASH_STEPS = {1.22, 1.1, 0.99, 0.87, 0.74, 0.61, 0.48, 0.33, 0.16};
	private static final float DASH_DAMAGE = 8.0F;
	/** Il laisse une image de lui à ces pas-là. */
	private static final Set<Integer> IMAGES = Set.of(0, 1, 2, 4, 6);

	private static final float SLASH_DAMAGE = 4.0F;
	private static final double SLASH_REACH = 3.5;
	private static final double SLASH_HEIGHT = 0.5;
	/** Ses griffes touchent ce qui est devant lui : 0,2 donne presque 80 degrés de chaque côté. */
	private static final double SLASH_ARC = 0.2;
	/** Ses coups repoussent à peine : la suite du combo doit pouvoir toucher. */
	private static final double SLASH_KNOCKBACK = 0.5;

	/** Quand il fonce, il touche ce qui passe à cette distance de lui. */
	private static final double RUSH_WIDTH = 0.35;
	/** Ses griffes sont tendues devant lui. */
	private static final double RUSH_REACH = 0.8;
	private static final double RUSH_KNOCKBACK = 1.0;
	/** Arrêté net : il lui reste moins que cette part de son élan. */
	private static final double CRASHED = 0.2;
	/** Il ne se jette pas dans un trou plus profond que ça. */
	private static final int MAX_FALL = 3;

	private static final DustParticleOptions CYAN_SPARK = new DustParticleOptions(0x39D2E4, 1.1F);
	private static final DustParticleOptions SPECTRAL_SPARK = new DustParticleOptions(0x46CDFF, 1.0F);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN_AGGRESSIVE = RawAnimation.begin().thenLoop("run_aggressive");
	private static final RawAnimation ATTACK_COMBO = RawAnimation.begin().thenPlayAndHold("attack_combo");
	private static final RawAnimation DASHING = RawAnimation.begin().thenPlayAndHold("dash");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 2;
	/** Vitesses réelles, en blocs par tick, auxquelles les pieds collent au sol. */
	private static final float WALK_PACE = 0.106F;
	private static final float RUN_PACE = 0.374F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;
	/** Ceux que sa course a déjà touchés : chacun ne prend qu'un coup. */
	private final Set<LivingEntity> struck = new HashSet<>();

	public Stalker(EntityType<? extends Stalker> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 30.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.ATTACK_DAMAGE, SLASH_DAMAGE)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	public static boolean checkSpawnRules(EntityType<Stalker> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || SculkersSpawning.isAtHome(Stalker.class, level, pos, random));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new StalkerAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, StalkerAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 6;
	}

	// ---- Actions

	public StalkerAction action() {
		return StalkerAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de son action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	private void begin(StalkerAction action) {
		actionTicks = 0;
		struck.clear();
		entityData.set(ACTION, action.ordinal());
	}

	void combo(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(StalkerAction.COMBO);
	}

	void dash(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(StalkerAction.DASH);
		playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.0F, 1.7F);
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
		if (action() != StalkerAction.NONE && isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level);
			}
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		StalkerAction action = action();
		switch (action) {
			case COMBO -> tickCombo(level);
			case DASH -> tickDash(level);
			default -> {
			}
		}
		if (action() == action && actionTicks >= action.ticks()) {
			begin(StalkerAction.NONE);
		}
	}

	private void tickCombo(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null && actionTicks < LUNGE_AIMED) {
			turnTo(target, 15.0F);
			if (isStepping() && distanceTo(target) > STEP_STOP) {
				Vec3 step = ahead().scale(STEP);
				setDeltaMovement(step.x, getDeltaMovement().y, step.z);
			}
		}
		if (actionTicks == FIRST_SLASH || actionTicks == SECOND_SLASH) {
			slash(level);
		} else if (actionTicks >= SPIN && actionTicks < SPIN_END) {
			if (actionTicks % 4 == 2) {
				playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.7F);
			}
			level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY(0.05), getZ(), 1, 0.6, 0.05, 0.6, 0.02);
		} else if (actionTicks >= LUNGE) {
			rush(level, actionTicks - LUNGE, LUNGE_STEPS, LUNGE_DAMAGE);
		}
	}

	private boolean isStepping() {
		return actionTicks < FIRST_SLASH && actionTicks >= FIRST_SLASH - STEP_TICKS
			|| actionTicks < SECOND_SLASH && actionTicks >= SECOND_SLASH - STEP_TICKS;
	}

	private void tickDash(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null && actionTicks < DASH_AIMED) {
			turnTo(target, 15.0F);
		}
		int step = actionTicks - DASH;
		if (step >= 0 && rush(level, step, DASH_STEPS, DASH_DAMAGE) && IMAGES.contains(step)) {
			StalkerAfterimage.leave(level, this, step == 0);
			level.sendParticles(SPECTRAL_SPARK, getX(), getY(0.5), getZ(), 6, 0.35, 0.6, 0.35, 0.0);
		}
	}

	private Vec3 ahead() {
		return Vec3.directionFromRotation(0.0F, yBodyRot);
	}

	// ---- Les griffes

	/** Griffe tout ce qui est devant lui, sauf les créatures du Sift. */
	private void slash(ServerLevel level) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.1F);
		AABB around = getBoundingBox().inflate(SLASH_REACH, SLASH_HEIGHT, SLASH_REACH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::canSlash)) {
			if (actionTicks == SECOND_SLASH && victim.getLastHurtByMob() == this) {
				// Sinon, la protection qui suit le premier coup annulerait toujours le second
				victim.damageCooldownTime = 0;
			}
			if (doHurtTarget(level, victim)) {
				victim.setDeltaMovement(victim.getDeltaMovement().scale(SLASH_KNOCKBACK));
				victim.syncVelocity = true;
				sparkle(level, victim, 8);
			}
		}
	}

	private boolean canHurt(LivingEntity victim) {
		return victim != this && !(victim instanceof SiftCreature) && victim.isAlive() && !victim.isSpectator();
	}

	private boolean canSlash(LivingEntity victim) {
		if (!canHurt(victim)) {
			return false;
		}
		AABB box = victim.getBoundingBox();
		double x = Mth.clamp(getX(), box.minX, box.maxX) - getX();
		double z = Mth.clamp(getZ(), box.minZ, box.maxZ) - getZ();
		Vec3 toward = position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize();
		return x * x + z * z <= SLASH_REACH * SLASH_REACH && toward.dot(ahead()) >= SLASH_ARC && hasLineOfSight(victim);
	}

	private void sparkle(ServerLevel level, LivingEntity victim, int count) {
		level.sendParticles(CYAN_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), count, 0.3, 0.4, 0.3, 0.0);
	}

	// ---- La course

	/**
	 * Un pas de sa course, tout droit. Elle s'arrête au bord du vide.
	 *
	 * @return vrai s'il a avancé
	 */
	private boolean rush(ServerLevel level, int step, double[] steps, float damage) {
		if (step >= steps.length) {
			return false;
		}
		if (step == 0) {
			playSound(SoundEvents.BREEZE_JUMP, 1.0F, 1.2F);
			playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6F, 1.6F);
		} else if (horizontalCollision && getDeltaMovement().dot(ahead()) < steps[step - 1] * CRASHED) {
			stun();
			return false;
		}
		Vec3 way = ahead().scale(steps[step]);
		if (!hasGround(level, position().add(way))) {
			setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
			return false;
		}
		setDeltaMovement(way.x, getDeltaMovement().y, way.z);
		AABB path = getBoundingBox().expandTowards(way.add(ahead().scale(RUSH_REACH))).inflate(RUSH_WIDTH, 0.0, RUSH_WIDTH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, path, this::canHurt)) {
			if (struck.add(victim)) {
				strike(level, victim, damage);
			}
			if (action() == StalkerAction.STUN) {
				setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
				return false;
			}
		}
		return true;
	}

	private void strike(ServerLevel level, LivingEntity victim, float damage) {
		// Un coup reçu juste avant ne protège pas de celui-ci
		victim.damageCooldownTime = 0;
		if (victim.hurtServer(level, damageSources().mobAttack(this), damage)) {
			playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.9F);
			Vec3 away = ahead().scale(RUSH_KNOCKBACK);
			victim.setDeltaMovement(away.x, 0.35, away.z);
			victim.syncVelocity = true;
			sparkle(level, victim, 16);
		}
	}

	private boolean hasGround(ServerLevel level, Vec3 at) {
		AABB below = getBoundingBox().move(position().vectorTo(at)).expandTowards(0.0, -MAX_FALL, 0.0);
		return !level.noCollision(this, below);
	}

	/** Un bouclier arrête sa course, mais pas ses coups de griffe. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == StalkerAction.DASH || action() == StalkerAction.COMBO && actionTicks >= LUNGE) {
			stun();
		}
	}

	private void stun() {
		begin(StalkerAction.STUN);
		playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 1.2F, 0.8F);
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != StalkerAction.NONE;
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
		return SoundEvents.PHANTOM_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PHANTOM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PHANTOM_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.8F;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOOL_STEP, 0.25F, 1.5F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Stalker>("main", SMOOTH, Stalker::animate));
	}

	private static PlayState animate(AnimationTest<Stalker> test) {
		Stalker stalker = test.animatable();
		StalkerAction action = stalker.action();
		test.controller().setTransitionTicks(action == StalkerAction.COMBO || action == StalkerAction.DASH ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case COMBO -> ATTACK_COMBO;
			case DASH -> DASHING;
			case STUN -> STUN;
			case NONE -> stalker.locomotion(test);
		});
	}

	/** Les jambes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<Stalker> test) {
		if (!test.isMoving()) {
			return isAggressive() ? IDLE_AGGRESSIVE : IDLE;
		}
		float pace = isAggressive() ? RUN_PACE : WALK_PACE;
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / pace, 0.6F, 1.8F));
		return isAggressive() ? RUN_AGGRESSIVE : WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
