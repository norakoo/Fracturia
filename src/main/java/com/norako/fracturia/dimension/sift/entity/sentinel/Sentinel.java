package com.norako.fracturia.dimension.sift.entity.sentinel;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.Vec3;

/**
 * Sentinel : il attaque de loin. Tête baissée, il la secoue de gauche à droite et ses feuilles s'envolent
 * vers sa proie. Il ne la voit alors plus : il marche tout droit jusqu'à la fin du barrage.
 */
public final class Sentinel extends Monster implements GeoEntity, SiftCreature {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Sentinel.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.7;
	private static final float SIGHT_RANGE = 24.0F;

	/** Pendant son barrage, il avance entre ces deux moments, à cette vitesse en blocs par tick. */
	private static final int MARCH_START = 10;
	private static final int MARCH_END = 45;
	private static final double MARCH_SPEED = 0.098;
	/** Il s'arrête plutôt que de tomber de plus haut que ça. */
	private static final double MARCH_DROP = 3.0;

	/** Ce nombre de darts d'un même barrage arrêtés par un bouclier l'étourdit. */
	private static final int BLOCKS_TO_STUN = 6;

	/** Combien vivent au même endroit, au plus : en surface, dans ses biomes préférés et dans les grottes. */
	private static final int MAX_NEARBY = 3;
	private static final int MAX_NEARBY_AT_HOME = 4;
	private static final int MAX_IN_CAVES = 1;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation ATTACK = RawAnimation.begin().thenPlayAndHold("attack");
	/** Fondu entre deux animations, en ticks. L'attaque part presque aussitôt. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Vitesse réelle, en blocs par tick, à laquelle les pattes de chaque animation collent au sol. */
	private static final float WALK_PACE = 0.056F;
	private static final float RUN_PACE = 0.25F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;
	/** Celui que visent les darts du barrage en cours. */
	private LivingEntity prey;
	private int blockedDarts;

	public Sentinel(EntityType<? extends Sentinel> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 26.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Il apparaît de jour comme de nuit, mais seulement sur le sol naturel du Sift : une base est à l'abri. */
	public static boolean checkSpawnRules(EntityType<Sentinel> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || SiftersSpawning.canSettle(Sentinel.class, level, pos, MAX_NEARBY, MAX_NEARBY_AT_HOME, MAX_IN_CAVES));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new SentinelBarrageGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, SentinelAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 5;
	}

	// ---- Actions

	public SentinelAction action() {
		return SentinelAction.values()[entityData.get(ACTION)];
	}

	private void begin(SentinelAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void barrage(LivingEntity target) {
		turnTo(target.position());
		prey = target;
		blockedDarts = 0;
		begin(SentinelAction.BARRAGE);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		SentinelAction action = action();
		if (action == SentinelAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == SentinelAction.BARRAGE) {
			tickBarrage(level);
		}
		if (action == action() && actionTicks >= action.ticks()) {
			begin(SentinelAction.NONE);
		}
	}

	private void tickBarrage(ServerLevel level) {
		if (actionTicks == 2) {
			playSound(SoundEvents.BREEZE_INHALE, 0.8F, 1.3F);
		}
		if (actionTicks >= MARCH_START && actionTicks < MARCH_END) {
			march();
		}
		for (DartSalvo salvo : DartSalvo.values()) {
			if (salvo.tick() == actionTicks) {
				release(level, salvo);
			}
		}
	}

	/** Avance droit devant lui, sans chercher sa cible. */
	private void march() {
		Vec3 step = Vec3.directionFromRotation(0.0F, yBodyRot).scale(MARCH_SPEED);
		boolean cliff = onGround() && level().noCollision(this, getBoundingBox().move(step.scale(4.0)).expandTowards(0.0, -MARCH_DROP, 0.0));
		if (!cliff) {
			setDeltaMovement(step.x, getDeltaMovement().y, step.z);
		}
	}

	private void release(ServerLevel level, DartSalvo salvo) {
		playSound(SoundEvents.BREEZE_SHOOT, 0.8F, 1.5F);
		playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1.0F, 1.2F);
		for (DartSalvo.Dart dart : salvo.darts()) {
			SentinelDart.launch(level, this, dart, prey);
		}
	}

	/** Un bouclier vient d'arrêter un de ses darts. */
	void dartBlocked() {
		if (++blockedDarts == BLOCKS_TO_STUN && isAlive()) {
			begin(SentinelAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 1.0F, getVoicePitch());
		}
	}

	/** Pendant ses actions, il ne décide plus de ses pas ni de son regard. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != SentinelAction.NONE;
	}

	// ---- Allure et sons

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	private void turnTo(Vec3 target) {
		float yaw = (float) (Mth.atan2(target.z - getZ(), target.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.95F;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SNIFFER_IDLE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SNIFFER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SNIFFER_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.ARMADILLO_STEP, 0.5F, 0.8F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Sentinel>("main", SMOOTH, Sentinel::animate));
	}

	private static PlayState animate(AnimationTest<Sentinel> test) {
		Sentinel sentinel = test.animatable();
		SentinelAction action = sentinel.action();
		test.controller().setTransitionTicks(action == SentinelAction.BARRAGE ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case BARRAGE -> ATTACK;
			case STUN -> STUN;
			case NONE -> sentinel.gait(test);
		});
	}

	/** Les pattes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation gait(AnimationTest<Sentinel> test) {
		boolean aggressive = isAggressive();
		if (!test.isMoving()) {
			return aggressive ? IDLE_AGGRESSIVE : IDLE;
		}
		float pace = walkAnimation.speed() / 4.0F;
		test.setControllerSpeed(Mth.clamp(pace / (aggressive ? RUN_PACE : WALK_PACE), 0.7F, 2.0F));
		return aggressive ? RUN : WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
