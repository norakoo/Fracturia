package com.norako.fracturia.dimension.sift.entity.nester;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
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
import net.minecraft.world.entity.Entity;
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
 * Nester : il galope vers sa proie, s'élance, la mord une fois, puis rôde autour d'elle avant de recharger.
 * Il esquive parfois les coups portés au corps à corps.
 */
public final class Nester extends Monster implements GeoEntity, SiftCreature {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Nester.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> GAIT = SynchedEntityData.defineId(Nester.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.7;
	private static final float SIGHT_RANGE = 24.0F;

	/** Moment où la gueule se referme (l'animation a deux ticks de retard chez le joueur), et jusqu'où elle attrape. */
	private static final int BITE_HIT = 9;
	private static final int LUNGE_HIT = 15;
	private static final double BITE_REACH = 2.8;

	/** Moment où il quitte le sol, et de quoi retomber juste devant sa cible. */
	private static final int LUNGE_LEAP = 7;
	private static final double LEAP_HEIGHT = 0.3;
	private static final double LEAP_FLIGHT = 6.0;
	private static final double LEAP_MAX = 0.75;
	private static final double LEAP_STOP = 1.2;

	private static final float DODGE_CHANCE = 0.3F;
	/** Longueur du pas de côté, en blocs, et vitesse qu'il demande. */
	private static final double DODGE_LENGTH = 1.4;
	private static final double DODGE_SPEED = 0.64;

	/** Combien vivent au même endroit, au plus, et dans ses biomes préférés. */
	private static final int MAX_NEARBY = 3;
	private static final int MAX_NEARBY_AT_HOME = 4;
	private static final double CROWD_RANGE = 32.0;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation PROWL = RawAnimation.begin().thenLoop("prowl");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation RUN_CHOMPING = RawAnimation.begin().thenLoop("run_chomping");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation BITE = RawAnimation.begin().thenPlayAndHold("bite");
	private static final RawAnimation LUNGE = RawAnimation.begin().thenPlayAndHold("attack");
	private static final RawAnimation DODGE_LEFT = RawAnimation.begin().thenPlayAndHold("dodge_left");
	private static final RawAnimation DODGE_RIGHT = RawAnimation.begin().thenPlayAndHold("dodge_right");
	/** Fondu entre deux animations, en ticks. Les attaques et les esquives partent presque aussitôt. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Vitesse réelle, en blocs par tick, à laquelle les pattes de chaque animation collent au sol. */
	private static final float WALK_PACE = 0.068F;
	private static final float PROWL_PACE = 0.085F;
	private static final float RUN_PACE = 0.25F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public Nester(EntityType<? extends Nester> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 24.0)
			.add(Attributes.ATTACK_DAMAGE, 5.0)
			.add(Attributes.ATTACK_KNOCKBACK, 0.5)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Il apparaît de jour comme de nuit, mais seulement sur le sol naturel du Sift : une base est à l'abri. */
	public static boolean checkSpawnRules(EntityType<Nester> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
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
		return level.getEntitiesOfClass(Nester.class, new AABB(pos).inflate(CROWD_RANGE)).size() < max;
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new NesterHuntGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, NesterAction.NONE.ordinal());
		entityData.define(GAIT, NesterGait.CALM.ordinal());
	}

	@Override
	public int souls() {
		return 4;
	}

	// ---- Actions

	public NesterAction action() {
		return NesterAction.values()[entityData.get(ACTION)];
	}

	void setGait(NesterGait gait) {
		entityData.set(GAIT, gait.ordinal());
	}

	private NesterGait gait() {
		return NesterGait.values()[entityData.get(GAIT)];
	}

	private void begin(NesterAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void bite(LivingEntity target) {
		turnTo(target.position(), 180.0F);
		begin(NesterAction.BITE);
	}

	void lunge(LivingEntity target) {
		turnTo(target.position(), 180.0F);
		begin(NesterAction.LUNGE);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		NesterAction action = action();
		if (action == NesterAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == NesterAction.BITE) {
			tickBite(level);
		} else if (action == NesterAction.LUNGE) {
			tickLunge(level);
		}
		if (action == action() && actionTicks >= action.ticks()) {
			begin(NesterAction.NONE);
		}
	}

	private void tickBite(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < BITE_HIT && target != null) {
			turnTo(target.position(), 15.0F);
		} else if (actionTicks == BITE_HIT) {
			snap(level, target);
		}
	}

	private void tickLunge(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < LUNGE_LEAP && target != null) {
			turnTo(target.position(), 20.0F);
		} else if (actionTicks == LUNGE_LEAP) {
			leap(target);
		} else if (actionTicks == LUNGE_HIT) {
			snap(level, target);
		}
	}

	/** Bondit vers l'endroit où se trouve la cible. En s'écartant à temps, elle l'évite. */
	private void leap(LivingEntity target) {
		double distance = target == null ? LEAP_STOP : target.position().subtract(position()).horizontalDistance();
		double speed = Mth.clamp((distance - LEAP_STOP) / LEAP_FLIGHT, 0.0, LEAP_MAX);
		setDeltaMovement(Vec3.directionFromRotation(0.0F, yBodyRot).scale(speed).add(0.0, LEAP_HEIGHT, 0.0));
		playSound(SoundEvents.FOX_AGGRO, 1.5F, 0.6F);
	}

	/** La gueule se referme. La cible a pu s'écarter depuis le début du coup. */
	private void snap(ServerLevel level, LivingEntity target) {
		playSound(SoundEvents.FOX_BITE, 1.5F, getVoicePitch());
		if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
			return;
		}
		Vec3 way = target.position().subtract(position());
		boolean ahead = way.dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.0;
		if (ahead && way.length() <= BITE_REACH) {
			doHurtTarget(level, target);
		}
	}

	// ---- Esquive

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isMelee(source) && !isInvulnerableTo(level, source) && canDodge() && dodge(source.getEntity())) {
			return false;
		}
		return super.hurtServer(level, source, damage);
	}

	/** Un coup donné de près par une créature : ni projectile, ni explosion, ni chute. */
	private static boolean isMelee(DamageSource source) {
		return source.isDirect() && source.getEntity() instanceof LivingEntity;
	}

	private boolean canDodge() {
		return isAlive() && !isNoAi() && onGround() && action() == NesterAction.NONE && random.nextFloat() < DODGE_CHANCE;
	}

	/** Fait un pas de côté, là où il y a la place. Sans place, il encaisse le coup. */
	private boolean dodge(Entity attacker) {
		turnTo(attacker.position(), 180.0F);
		Vec3 right = Vec3.directionFromRotation(0.0F, yBodyRot + 90.0F);
		boolean toTheRight = random.nextBoolean();
		if (!hasGroundAt(right.scale(toTheRight ? DODGE_LENGTH : -DODGE_LENGTH))) {
			toTheRight = !toTheRight;
			if (!hasGroundAt(right.scale(toTheRight ? DODGE_LENGTH : -DODGE_LENGTH))) {
				return false;
			}
		}
		if (attacker instanceof LivingEntity living) {
			setLastHurtByMob(living);
		}
		getNavigation().stop();
		begin(toTheRight ? NesterAction.DODGE_RIGHT : NesterAction.DODGE_LEFT);
		setDeltaMovement(right.scale(toTheRight ? DODGE_SPEED : -DODGE_SPEED));
		playSound(SoundEvents.BREEZE_SLIDE, 0.8F, 1.4F);
		return true;
	}

	/** Vrai s'il peut s'y tenir, sans mur et sans vide sous les pattes. */
	private boolean hasGroundAt(Vec3 step) {
		AABB there = getBoundingBox().move(step);
		return level().noCollision(this, there) && !level().noCollision(this, there.move(0.0, -1.0, 0.0));
	}

	/** Une morsure arrêtée par un bouclier l'étourdit. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == NesterAction.BITE || action() == NesterAction.LUNGE) {
			begin(NesterAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 1.0F, getVoicePitch());
		}
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != NesterAction.NONE;
	}

	// ---- Allure et sons

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	private void turnTo(Vec3 target, float maxTurn) {
		float wanted = (float) (Mth.atan2(target.z - getZ(), target.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		float yaw = Mth.approachDegrees(yBodyRot, wanted, maxTurn);
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.85F;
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
		playSound(SoundEvents.ARMADILLO_STEP, 0.5F, 0.7F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Nester>("main", SMOOTH, Nester::animate));
	}

	private static PlayState animate(AnimationTest<Nester> test) {
		Nester nester = test.animatable();
		NesterAction action = nester.action();
		boolean smooth = action == NesterAction.NONE || action == NesterAction.STUN;
		test.controller().setTransitionTicks(smooth ? SMOOTH : SNAPPY);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case BITE -> BITE;
			case LUNGE -> LUNGE;
			case DODGE_LEFT -> DODGE_LEFT;
			case DODGE_RIGHT -> DODGE_RIGHT;
			case STUN -> STUN;
			case NONE -> nester.locomotion(test);
		});
	}

	/** Les pattes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<Nester> test) {
		NesterGait gait = gait();
		if (!test.isMoving()) {
			return gait == NesterGait.CALM ? IDLE : IDLE_AGGRESSIVE;
		}
		float pace = switch (gait) {
			case CALM -> WALK_PACE;
			case PROWL -> PROWL_PACE;
			case CHARGE, CHOMP -> RUN_PACE;
		};
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / pace, 0.7F, 2.0F));
		return switch (gait) {
			case CALM -> WALK;
			case PROWL -> PROWL;
			case CHARGE -> RUN;
			case CHOMP -> RUN_CHOMPING;
		};
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
