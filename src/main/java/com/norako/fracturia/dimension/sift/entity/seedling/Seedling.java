package com.norako.fracturia.dimension.sift.entity.seedling;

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
import java.util.List;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seedling : le plus faible des Sifteurs. Il vit en petits groupes partout dans le Sift, mord,
 * et avale les projectiles qu'on lui tire de face.
 */
public final class Seedling extends Monster implements GeoEntity, SiftCreature {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Seedling.class, EntityDataSerializers.INT);
	/** Compte les bonds, pour que l'animation reparte pile avec chacun. */
	private static final EntityDataAccessor<Integer> HOPS = SynchedEntityData.defineId(Seedling.class, EntityDataSerializers.INT);

	/** Moment où la gueule se referme pendant la morsure. */
	private static final int BITE_HIT = 11;
	private static final double BITE_REACH = 1.0;
	private static final double STROLL_SPEED = 0.8;
	private static final float CHASE_RANGE = 24.0F;

	/** Élan vers le haut d'un bond, et de quoi monter un bloc. */
	private static final double HOP_POWER = 0.22;
	private static final double CLIMB_POWER = 0.44;
	/** Il rebondit sur ses pattes avant de quitter le sol. */
	private static final int HOP_START = 3;

	/** Combien vivent au même endroit, et une chance sur combien qu'un nouveau groupe arrive à chaque essai du jeu. */
	private static final int MAX_NEARBY = 3;
	private static final int GROUP_RARITY = 400;
	/** Les mêmes réglages dans ses biomes préférés. */
	private static final int MAX_NEARBY_AT_HOME = 6;
	private static final int GROUP_RARITY_AT_HOME = 130;
	/** Taille de cet endroit : large, mais peu épais, pour que ceux des grottes ne comptent pas pour la surface. */
	private static final double CROWD_RANGE = 64.0;
	private static final double CROWD_HEIGHT = 24.0;
	private static final double GROUP_RANGE = 12.0;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation HOP = RawAnimation.begin().thenPlayAndHold("hop");
	private static final RawAnimation BITE = RawAnimation.begin().thenPlayAndHold("bite");
	private static final RawAnimation OPEN_MOUTH = RawAnimation.begin().thenPlayAndHold("open_mouth");
	private static final RawAnimation SWALLOW = RawAnimation.begin().thenPlayAndHold("swallow");
	/** Fondu entre deux animations, en ticks. Les gestes rapides partent presque aussitôt. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final SeedlingMouth mouth = new SeedlingMouth(this);
	private int actionTicks;
	private Vec3 landing = Vec3.ZERO;
	private boolean climbing;
	/** Côté client : le dernier bond animé. */
	private int shownHop;

	public Seedling(EntityType<? extends Seedling> type, Level level) {
		super(type, level);
		xpReward = 3;
		moveControl = new SeedlingMoveControl(this);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 12.0)
			.add(Attributes.ATTACK_DAMAGE, 3.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.FOLLOW_RANGE, CHASE_RANGE);
	}

	/** Il apparaît de jour comme de nuit, mais seulement sur le sol naturel du Sift : une base est à l'abri. */
	public static boolean checkSpawnRules(EntityType<Seedling> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!checkMobSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		if (reason != EntitySpawnReason.NATURAL) {
			return true;
		}
		BlockState ground = level.getBlockState(pos.below());
		return (ground.is(FracturiaTags.SIFT_GROUND) || ground.is(FracturiaTags.SCULK_SPREADS_ON)) && hasRoom(level, pos, random);
	}

	/** Un nouveau groupe arrive rarement, mais une fois le premier là, les autres le rejoignent sans attendre. */
	private static boolean hasRoom(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
		boolean home = level.getBiome(pos).is(FracturiaTags.SEEDLING_HOMES);
		List<Seedling> neighbours = level.getEntitiesOfClass(Seedling.class, new AABB(pos).inflate(CROWD_RANGE, CROWD_HEIGHT, CROWD_RANGE));
		if (neighbours.size() >= (home ? MAX_NEARBY_AT_HOME : MAX_NEARBY)) {
			return false;
		}
		return neighbours.stream().anyMatch(seedling -> seedling.blockPosition().closerThan(pos, GROUP_RANGE))
			|| random.nextInt(home ? GROUP_RARITY_AT_HOME : GROUP_RARITY) == 0;
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new SeedlingBiteGoal(this));
		goalSelector.addGoal(4, new SeedlingRestGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, SeedlingAction.NONE.ordinal());
		entityData.define(HOPS, 0);
	}

	@Override
	public int souls() {
		return 2;
	}

	// ---- Actions

	public SeedlingAction action() {
		return SeedlingAction.values()[entityData.get(ACTION)];
	}

	void begin(SeedlingAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void bite(LivingEntity target) {
		face(target.position().subtract(position()));
		begin(SeedlingAction.BITE);
	}

	/** Bondit vers un point tout proche. */
	void hop(Vec3 landing, boolean climbing) {
		this.landing = landing;
		this.climbing = climbing;
		face(landing.subtract(position()));
		begin(SeedlingAction.HOP);
		entityData.set(HOPS, entityData.get(HOPS) + 1);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			mouth.tick();
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		SeedlingAction action = action();
		actionTicks++;
		switch (action) {
			case BITE -> {
				if (actionTicks == BITE_HIT) {
					closeOnTarget(level);
				}
			}
			case SWALLOW -> chew();
			case HOP -> glide();
			case NONE, SIT -> {
				if (mouth.seesProjectile(level)) {
					begin(SeedlingAction.OPEN_MOUTH);
				}
			}
			default -> {
			}
		}
		if (action.ticks() > 0 && action == action() && actionTicks >= action.ticks() && !isMidHop()) {
			begin(SeedlingAction.NONE);
		}
	}

	private boolean isMidHop() {
		return action() == SeedlingAction.HOP && !onGround() && !isInWater();
	}

	/** Avance d'un pas égal jusqu'au point visé, même s'il a d'abord buté contre un bloc à monter. */
	private void glide() {
		if (hurtTime > 0) {
			return;
		}
		double rise = getDeltaMovement().y;
		if (actionTicks == HOP_START) {
			rise = climbing ? CLIMB_POWER : HOP_POWER;
			playSound(SoundEvents.RABBIT_JUMP, 0.3F, getVoicePitch());
		}
		Vec3 way = landing.subtract(position()).multiply(1.0, 0.0, 1.0);
		Vec3 step = way.scale(1.0 / Math.max(1, SeedlingAction.HOP.ticks() + 1 - actionTicks));
		setDeltaMovement(step.x, rise, step.z);
		needsSync = true;
	}

	/** La cible a pu s'écarter depuis le début de la morsure. */
	private void closeOnTarget(ServerLevel level) {
		playSound(SoundEvents.FOX_BITE, 1.0F, getVoicePitch());
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
			return;
		}
		Vec3 front = Vec3.directionFromRotation(0.0F, yBodyRot);
		boolean ahead = target.position().subtract(position()).dot(front) > 0.0;
		if (ahead && getBoundingBox().inflate(BITE_REACH, 0.3, BITE_REACH).intersects(target.getBoundingBox())) {
			doHurtTarget(level, target);
		}
	}

	/** Deux coups de dents, il avale, puis un petit rot. */
	private void chew() {
		switch (actionTicks) {
			case 1 -> playSound(SoundEvents.FOX_BITE, 1.0F, getVoicePitch());
			case 7, 11 -> playSound(SoundEvents.FOX_EAT, 1.0F, getVoicePitch());
			case 19 -> playSound(SoundEvents.PLAYER_BURP, 0.6F, getVoicePitch());
			default -> {
			}
		}
	}

	/** Une morsure arrêtée par un bouclier l'étourdit. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == SeedlingAction.BITE) {
			begin(SeedlingAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 1.0F, getVoicePitch());
		}
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action().isPlanted();
	}

	// ---- Projectiles

	/** Le jeu demande ici si un projectile qui touche la créature doit rebondir : le Seedling, lui, l'avale. */
	@Override
	public ProjectileDeflection deflection(Projectile projectile) {
		if (!level().isClientSide() && mouth.canSwallow(projectile)) {
			return (swallowed, entity, random, power) -> mouth.swallow(swallowed);
		}
		return super.deflection(projectile);
	}

	@Override
	public boolean requiresCustomPersistence() {
		return super.requiresCustomPersistence() || mouth.isHoldingTrident();
	}

	@Override
	public void remove(RemovalReason reason) {
		if (reason.shouldDestroy() && level() instanceof ServerLevel level) {
			mouth.dropTridents(level);
		}
		super.remove(reason);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		mouth.save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		mouth.load(input);
	}

	// ---- Allure et sons

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	private void face(Vec3 direction) {
		float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.5F;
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
		playSound(SoundEvents.ARMADILLO_STEP, 0.3F, 1.2F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Seedling>("main", SMOOTH, Seedling::animate));
	}

	private static PlayState animate(AnimationTest<Seedling> test) {
		Seedling seedling = test.animatable();
		SeedlingAction action = seedling.action();
		test.controller().setTransitionTicks(action.isPlanted() && action != SeedlingAction.STUN ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		if (action == SeedlingAction.HOP) {
			seedling.restartHop(test.controller());
		}
		return test.setAndContinue(switch (action) {
			case SIT -> SIT;
			case HOP -> HOP;
			case BITE -> BITE;
			case STUN -> STUN;
			case OPEN_MOUTH -> OPEN_MOUTH;
			case SWALLOW -> SWALLOW;
			case NONE -> seedling.gait(test);
		});
	}

	/** Un bond en suit un autre : l'animation reprend au début, sans fondu puisqu'elle finit comme elle commence. */
	private void restartHop(AnimationController<Seedling> controller) {
		int hop = entityData.get(HOPS);
		if (hop != shownHop && HOP.equals(controller.getCurrentRawAnimation())) {
			controller.reset();
			controller.setTransitionTicks(0);
		}
		shownHop = hop;
	}

	/** En chasse, les pattes vont plus ou moins vite selon la vitesse réelle. Sinon il se déplace par bonds, ou nage. */
	private RawAnimation gait(AnimationTest<Seedling> test) {
		if (test.isMoving() && (isAggressive() || isInWater())) {
			test.setControllerSpeed(Mth.clamp(walkAnimation.speed() * 3.0F, 0.8F, 2.0F));
			return RUN;
		}
		return isAggressive() ? IDLE_AGGRESSIVE : IDLE;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
