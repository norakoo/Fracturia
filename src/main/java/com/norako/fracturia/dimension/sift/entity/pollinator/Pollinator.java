package com.norako.fracturia.dimension.sift.entity.pollinator;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTags;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pollinator : l'évolution du Seedling. Il reste à distance et crache des globes de graines qui éclatent,
 * et repousse d'un coup de langue ceux qui s'approchent trop.
 */
public final class Pollinator extends Monster implements GeoEntity, SiftCreature {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Pollinator.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.65;
	private static final float SIGHT_RANGE = 24.0F;

	/** Moment où la langue est tendue, et jusqu'où elle touche. */
	private static final int STRIKE_HIT = 11;
	private static final double STRIKE_REACH = 3.0;

	/** Moment où le globe quitte la gueule (l'animation a deux ticks de retard chez le joueur), et d'où il part. */
	private static final int SPIT_SHOT = 22;
	private static final double MOUTH_HEIGHT = 1.1;
	private static final double MOUTH_FORWARD = 0.1;
	/** Vitesse du globe, en blocs par tick, et durée du vol. */
	private static final double GLOBE_SPEED = 0.55;
	private static final double MIN_FLIGHT = 8.0;
	private static final double MAX_FLIGHT = 26.0;

	/** Combien vivent au même endroit, au plus, et dans ses biomes préférés. */
	private static final int MAX_NEARBY = 4;
	private static final int MAX_NEARBY_AT_HOME = 6;
	private static final double CROWD_RANGE = 32.0;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation STRIKE = RawAnimation.begin().thenPlayAndHold("strike");
	private static final RawAnimation SPIT = RawAnimation.begin().thenPlayAndHold("spit");
	/** Fondu entre deux animations, en ticks. Les attaques partent presque aussitôt. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Vitesse réelle, en blocs par tick, à laquelle les pattes de chaque animation collent au sol. */
	private static final float WALK_PACE = 0.033F;
	private static final float RUN_PACE = 0.122F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public Pollinator(EntityType<? extends Pollinator> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.ATTACK_DAMAGE, 3.0)
			.add(Attributes.ATTACK_KNOCKBACK, 0.5)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Il apparaît de jour comme de nuit, mais seulement sur le sol naturel du Sift : une base est à l'abri. */
	public static boolean checkSpawnRules(EntityType<Pollinator> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!checkMobSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		if (reason != EntitySpawnReason.NATURAL) {
			return true;
		}
		BlockState ground = level.getBlockState(pos.below());
		return (ground.is(FracturiaTags.SIFT_GROUND) || ground.is(FracturiaTags.SCULK_SPREADS_ON)) && hasRoom(level, pos);
	}

	private static boolean hasRoom(ServerLevelAccessor level, BlockPos pos) {
		int max = level.getBiome(pos).is(FracturiaTags.SEEDLING_HOMES) ? MAX_NEARBY_AT_HOME : MAX_NEARBY;
		return level.getEntitiesOfClass(Pollinator.class, new AABB(pos).inflate(CROWD_RANGE)).size() < max;
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new PollinatorAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, PollinatorAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 3;
	}

	// ---- Actions

	public PollinatorAction action() {
		return PollinatorAction.values()[entityData.get(ACTION)];
	}

	private void begin(PollinatorAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void strike(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(PollinatorAction.STRIKE);
	}

	void spit(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(PollinatorAction.SPIT);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		PollinatorAction action = action();
		if (action == PollinatorAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == PollinatorAction.STRIKE) {
			tickStrike(level);
		} else if (action == PollinatorAction.SPIT) {
			tickSpit(level);
		}
		if (action == action() && actionTicks >= action.ticks()) {
			begin(PollinatorAction.NONE);
		}
	}

	private void tickStrike(ServerLevel level) {
		if (actionTicks == STRIKE_HIT - 2) {
			playSound(SoundEvents.FROG_TONGUE, 1.5F, getVoicePitch());
		} else if (actionTicks == STRIKE_HIT) {
			lash(level);
		}
	}

	/** La cible a pu s'écarter depuis le début du coup. */
	private void lash(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
			return;
		}
		Vec3 way = target.position().subtract(position());
		boolean ahead = way.dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.0;
		if (ahead && way.length() <= STRIKE_REACH) {
			doHurtTarget(level, target);
		}
	}

	/** Il suit sa cible des yeux pendant que son ventre se remplit. */
	private void tickSpit(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < SPIT_SHOT && target != null) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == 2) {
			playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F, 0.6F);
		} else if (actionTicks == SPIT_SHOT) {
			playSound(SoundEvents.LLAMA_SPIT, 1.5F, 0.7F);
			launch(level, target);
		}
	}

	/** Lance le globe en cloche, pour qu'il retombe sur la cible. Sans cible, il part droit devant. */
	private void launch(ServerLevel level, LivingEntity target) {
		Vec3 front = Vec3.directionFromRotation(0.0F, yBodyRot);
		Vec3 mouth = position().add(front.scale(MOUTH_FORWARD)).add(0.0, MOUTH_HEIGHT, 0.0);
		Vec3 aim = target == null ? position().add(front.scale(6.0)) : target.position().add(0.0, target.getBbHeight() * 0.4, 0.0);
		Vec3 way = aim.subtract(mouth);
		double flight = Mth.clamp(way.horizontalDistance() / GLOBE_SPEED, MIN_FLIGHT, MAX_FLIGHT);

		SeedGlobe globe = new SeedGlobe(FracturiaEntities.SEED_GLOBE, level);
		globe.setOwner(this);
		globe.snapTo(mouth.x, mouth.y, mouth.z, yBodyRot, 0.0F);
		globe.setDeltaMovement(way.scale(1.0 / flight).add(0.0, SeedGlobe.GRAVITY * (flight + 1.0) / 2.0, 0.0));
		level.addFreshEntity(globe);
	}

	/** Une langue arrêtée par un bouclier l'étourdit. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == PollinatorAction.STRIKE) {
			begin(PollinatorAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 1.0F, getVoicePitch());
		}
	}

	/** Il reste planté sur place pendant toutes ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != PollinatorAction.NONE;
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
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.2F;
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
		playSound(SoundEvents.ARMADILLO_STEP, 0.4F, 0.9F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Pollinator>("main", SMOOTH, Pollinator::animate));
	}

	private static PlayState animate(AnimationTest<Pollinator> test) {
		Pollinator pollinator = test.animatable();
		PollinatorAction action = pollinator.action();
		boolean attacking = action == PollinatorAction.STRIKE || action == PollinatorAction.SPIT;
		test.controller().setTransitionTicks(attacking ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case STRIKE -> STRIKE;
			case SPIT -> SPIT;
			case STUN -> STUN;
			case NONE -> pollinator.gait(test);
		});
	}

	/** Les pattes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation gait(AnimationTest<Pollinator> test) {
		if (!test.isMoving()) {
			return isAggressive() ? IDLE_AGGRESSIVE : IDLE;
		}
		boolean running = isAggressive();
		float pace = walkAnimation.speed() / 4.0F;
		test.setControllerSpeed(Mth.clamp(pace / (running ? RUN_PACE : WALK_PACE), 0.7F, 2.0F));
		return running ? RUN : WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
