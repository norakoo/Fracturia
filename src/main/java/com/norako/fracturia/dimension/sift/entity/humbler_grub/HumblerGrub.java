package com.norako.fracturia.dimension.sift.entity.humbler_grub;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.Humbler;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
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
import org.jspecify.annotations.Nullable;

/**
 * Humbler Grub : lent, il reste loin de sa cible et lui crache de l'acide, qui laisse une flaque explosive.
 * Il s'éloigne quand on l'approche. Le frapper avant qu'il crache annule son attaque et l'étourdit.
 */
public final class HumblerGrub extends Monster implements GeoEntity, Humbler {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HumblerGrub.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.75;
	private static final float SIGHT_RANGE = 24.0F;

	/** Moment où l'acide quitte la bouche (l'animation a deux ticks de retard chez le joueur), et d'où il part. */
	private static final int SPIT_SHOT = 19;
	private static final double MOUTH_HEIGHT = 0.7;
	private static final double MOUTH_FORWARD = 1.2;
	/** À partir de quand il bave. Il se cabre alors, et sa bouche est plus haute qu'au moment du tir. */
	private static final int SPIT_DROOL = 11;
	private static final double DROOL_LIFT = 0.3;
	/** Vitesse de l'acide, en blocs par tick, et durée du vol. */
	private static final double ACID_SPEED = 0.65;
	private static final double MIN_FLIGHT = 6.0;
	private static final double MAX_FLIGHT = 24.0;
	private static final DustParticleOptions DROOL = new DustParticleOptions(0xC4FF2E, 0.8F);

	/** Le seul biome où il vit aussi en surface. */
	private static final Identifier HOME = Fracturia.id("fungal_sporefields");
	/** Combien vivent au même endroit, au plus : à la surface de ce biome, et dans les grottes. */
	private static final int MAX_NEARBY_AT_HOME = 3;
	private static final int MAX_IN_CAVES = 3;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation SPIT = RawAnimation.begin().thenPlayAndHold("attack");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Vitesse réelle, en blocs par tick, à laquelle la queue colle au sol. */
	private static final float WALK_PACE = 0.031F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public HumblerGrub(EntityType<? extends HumblerGrub> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 14.0)
			.add(Attributes.MOVEMENT_SPEED, 0.2)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Sous terre dans tout le Sift, et à la surface des Fungal Sporefields. */
	public static boolean checkSpawnRules(EntityType<HumblerGrub> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL
				|| SiftersSpawning.canSettle(HumblerGrub.class, level, pos, level.getBiome(pos).is(HOME) ? MAX_NEARBY_AT_HOME : 0, MAX_IN_CAVES));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new HumblerGrubAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HumblerGrubAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 3;
	}

	// ---- Actions

	public HumblerGrubAction action() {
		return HumblerGrubAction.values()[entityData.get(ACTION)];
	}

	private void begin(HumblerGrubAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void spit(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(HumblerGrubAction.SPIT);
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		HumblerGrubAction action = action();
		if (action == HumblerGrubAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == HumblerGrubAction.SPIT) {
			tickSpit(level);
		}
		if (actionTicks >= action.ticks()) {
			begin(HumblerGrubAction.NONE);
		}
	}

	/** Il suit sa cible des yeux pendant que l'acide remonte. */
	private void tickSpit(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < SPIT_SHOT && target != null) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == 2) {
			playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F, 0.6F);
		} else if (actionTicks == SPIT_SHOT) {
			playSound(SoundEvents.LLAMA_SPIT, 1.5F, 0.6F);
			launch(level, target);
		} else if (actionTicks >= SPIT_DROOL && actionTicks < SPIT_SHOT) {
			Vec3 mouth = mouth();
			level.sendParticles(DROOL, mouth.x, mouth.y + DROOL_LIFT, mouth.z, 2, 0.08, 0.05, 0.08, 0.0);
		}
	}

	private Vec3 mouth() {
		return position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(MOUTH_FORWARD)).add(0.0, MOUTH_HEIGHT, 0.0);
	}

	/** Lance l'acide en cloche, pour qu'il retombe aux pieds de la cible. Sans cible, il part droit devant. */
	private void launch(ServerLevel level, @Nullable LivingEntity target) {
		Vec3 mouth = mouth();
		Vec3 aim = target == null ? position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(6.0)) : target.position().add(0.0, target.getBbHeight() * 0.3, 0.0);
		Vec3 way = aim.subtract(mouth);
		double flight = Mth.clamp(way.horizontalDistance() / ACID_SPEED, MIN_FLIGHT, MAX_FLIGHT);

		AcidSpit acid = new AcidSpit(FracturiaEntities.ACID_SPIT, level);
		acid.setOwner(this);
		acid.setPos(mouth);
		acid.setDeltaMovement(way.scale(1.0 / flight).add(0.0, AcidSpit.GRAVITY * (flight + 1.0) / 2.0, 0.0));
		level.addFreshEntity(acid);
	}

	/** Un coup reçu avant le tir annule son crachat. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() != null && action() == HumblerGrubAction.SPIT && actionTicks < SPIT_SHOT) {
			begin(HumblerGrubAction.STUN);
			playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.0F, 0.8F);
		}
		return hurt;
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != HumblerGrubAction.NONE;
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
		return super.getVoicePitch() * 0.7F;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SILVERFISH_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SILVERFISH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SILVERFISH_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.2F, 0.7F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<HumblerGrub>("main", SMOOTH, HumblerGrub::animate));
	}

	private static PlayState animate(AnimationTest<HumblerGrub> test) {
		HumblerGrub grub = test.animatable();
		HumblerGrubAction action = grub.action();
		test.controller().setTransitionTicks(action == HumblerGrubAction.SPIT ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SPIT -> SPIT;
			case STUN -> STUN;
			case NONE -> grub.locomotion(test);
		});
	}

	/** La queue va plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<HumblerGrub> test) {
		if (!test.isMoving()) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / WALK_PACE, 0.7F, 3.0F));
		return WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
