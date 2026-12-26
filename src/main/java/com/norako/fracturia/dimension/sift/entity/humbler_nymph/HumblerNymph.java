package com.norako.fracturia.dimension.sift.entity.humbler_nymph;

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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Humbler Nymph : il fonce sur sa cible et tourne sur lui-même pour la trancher avec ses bras-lames.
 * Un bouclier arrête ses lames et l'étourdit.
 */
public final class HumblerNymph extends Monster implements GeoEntity, Humbler {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HumblerNymph.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.75;
	private static final float SIGHT_RANGE = 24.0F;

	/** Moments où ses lames tranchent (l'animation a deux ticks de retard chez le joueur). */
	private static final int FIRST_CUT = 11;
	private static final int SECOND_CUT = 21;
	/** Portée de ses lames tout autour de lui, en blocs. */
	private static final double BLADE_REACH = 2.6;
	/** Le premier coup pousse peu, pour que le second porte aussi si la cible ne bouge pas. */
	private static final double FIRST_KNOCKBACK = 0.1;
	private static final double SECOND_KNOCKBACK = 0.6;
	/** Il avance encore en tournant : de quand à quand, et de combien par tick. */
	private static final int DRIVE_START = 5;
	private static final int DRIVE_END = 27;
	private static final double DRIVE_SPEED = 0.09;
	/** Il ne rentre pas dans sa cible. */
	private static final double DRIVE_STOP = 1.3;
	/** Quand ses lames tournent assez vite pour laisser une traînée, en ticks : début, plein, déclin et fin. */
	private static final float TRAIL_START = 7.0F;
	private static final float TRAIL_FULL = 10.0F;
	private static final float TRAIL_FADE = 20.0F;
	private static final float TRAIL_END = 26.0F;
	private static final DustParticleOptions DUST = new DustParticleOptions(0x969CAC, 1.0F);
	private static final DustParticleOptions CYAN_SPARK = new DustParticleOptions(0xDFFAFF, 1.0F);
	private static final DustParticleOptions PINK_SPARK = new DustParticleOptions(0xF0C4EC, 1.0F);

	/** Le seul biome où il vit aussi en surface. */
	private static final Identifier HOME = Fracturia.id("fungal_sporefields");
	/** Combien vivent au même endroit, au plus : à la surface de ce biome, et dans les grottes. */
	private static final int MAX_NEARBY_AT_HOME = 3;
	private static final int MAX_IN_CAVES = 3;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation SPIN = RawAnimation.begin().thenPlayAndHold("spin");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Arrêté dans son premier tour, il rebondit en arrière. Après, il a trop tourné pour revenir en fondu. */
	private static final int FIRST_TURN = 15;
	/** Vitesse réelle, en blocs par tick, à laquelle les pieds collent au sol. */
	private static final float WALK_PACE = 0.2F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;
	/** Côté client : ce que montre l'animation, et depuis combien de ticks il tournait. */
	private HumblerNymphAction shown = HumblerNymphAction.NONE;
	private int spunTicks;

	public HumblerNymph(EntityType<? extends HumblerNymph> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 18.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.ATTACK_DAMAGE, 4.0)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Sous terre dans tout le Sift, et à la surface des Fungal Sporefields. */
	public static boolean checkSpawnRules(EntityType<HumblerNymph> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL
				|| SiftersSpawning.canSettle(HumblerNymph.class, level, pos, level.getBiome(pos).is(HOME) ? MAX_NEARBY_AT_HOME : 0, MAX_IN_CAVES));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new HumblerNymphAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HumblerNymphAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 3;
	}

	// ---- Actions

	public HumblerNymphAction action() {
		return HumblerNymphAction.values()[entityData.get(ACTION)];
	}

	private void begin(HumblerNymphAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void spin(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(HumblerNymphAction.SPIN);
	}

	/** Le joueur compte aussi les ticks de l'action, pour la traînée et la poussière. */
	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (ACTION.equals(accessor) && level().isClientSide()) {
			spunTicks = actionTicks;
			actionTicks = 0;
		}
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level) {
			if (isAlive()) {
				tickAction(level);
			}
		} else if (action() != HumblerNymphAction.NONE) {
			actionTicks++;
			raiseDust();
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		HumblerNymphAction action = action();
		if (action == HumblerNymphAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == HumblerNymphAction.SPIN) {
			tickSpin(level);
		}
		if (actionTicks >= action().ticks()) {
			begin(HumblerNymphAction.NONE);
		}
	}

	/** Il avance sur sa cible en tournant, et tranche deux fois. */
	private void tickSpin(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null) {
			turnTo(target, 8.0F);
		}
		boolean close = target != null && distanceTo(target) < DRIVE_STOP;
		if (actionTicks >= DRIVE_START && actionTicks <= DRIVE_END && !close) {
			Vec3 drive = Vec3.directionFromRotation(0.0F, yBodyRot).scale(DRIVE_SPEED);
			setDeltaMovement(drive.x, getDeltaMovement().y, drive.z);
		}
		if (actionTicks == 2) {
			playSound(SoundEvents.BREEZE_CHARGE, 0.8F, 1.6F);
		} else if (actionTicks == FIRST_CUT) {
			cut(level, FIRST_KNOCKBACK);
		} else if (actionTicks == SECOND_CUT) {
			cut(level, SECOND_KNOCKBACK);
		}
	}

	/** Tranche tout ce qui l'entoure, sauf les créatures du Sift. Un bouclier l'arrête net. */
	private void cut(ServerLevel level, double knockback) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.8F);
		AABB around = getBoundingBox().inflate(BLADE_REACH, 0.0, BLADE_REACH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::canCut)) {
			if (doHurtTarget(level, victim)) {
				victim.push(position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(knockback));
				victim.syncVelocity = true;
				double y = victim.getY(0.6);
				level.sendParticles(ParticleTypes.SWEEP_ATTACK, victim.getX(), y, victim.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
				level.sendParticles(CYAN_SPARK, victim.getX(), y, victim.getZ(), 8, 0.35, 0.35, 0.35, 0.0);
				level.sendParticles(PINK_SPARK, victim.getX(), y, victim.getZ(), 5, 0.35, 0.35, 0.35, 0.0);
			}
			if (action() != HumblerNymphAction.SPIN) {
				return;
			}
		}
	}

	private boolean canCut(LivingEntity victim) {
		if (victim == this || victim instanceof SiftCreature || !victim.isAlive() || victim.isSpectator()) {
			return false;
		}
		AABB box = victim.getBoundingBox();
		double x = Mth.clamp(getX(), box.minX, box.maxX) - getX();
		double z = Mth.clamp(getZ(), box.minZ, box.maxZ) - getZ();
		return x * x + z * z <= BLADE_REACH * BLADE_REACH && hasLineOfSight(victim);
	}

	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == HumblerNymphAction.SPIN) {
			begin(HumblerNymphAction.STUN);
			playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 1.2F, 0.7F);
		}
	}

	/** Force de la traînée derrière ses lames, de 0 à 1. */
	public float trail(float partialTick) {
		if (action() != HumblerNymphAction.SPIN) {
			return 0.0F;
		}
		float ticks = actionTicks + partialTick;
		return Mth.clamp((ticks - TRAIL_START) / (TRAIL_FULL - TRAIL_START), 0.0F, 1.0F)
			* Mth.clamp((TRAIL_END - ticks) / (TRAIL_END - TRAIL_FADE), 0.0F, 1.0F);
	}

	private void raiseDust() {
		float strength = trail(0.0F);
		for (int i = 0; i < Math.round(strength * 4.0F); i++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double distance = 1.0 + random.nextDouble() * 1.6;
			level().addParticle(DUST, getX() + Mth.cos(angle) * distance, getY() + 0.1 + random.nextDouble() * 0.3, getZ() + Mth.sin(angle) * distance, 0.0, 0.05, 0.0);
		}
	}

	/** Il ne marche pendant aucune de ses actions : en tournant, il glisse sur sa lancée. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != HumblerNymphAction.NONE;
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
		return SoundEvents.ENDERMITE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENDERMITE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENDERMITE_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.SPIDER_STEP, 0.25F, 1.3F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<HumblerNymph>("main", SMOOTH, HumblerNymph::animate));
	}

	private static PlayState animate(AnimationTest<HumblerNymph> test) {
		HumblerNymph nymph = test.animatable();
		HumblerNymphAction action = nymph.action();
		test.controller().setTransitionTicks(nymph.blend(action));
		nymph.shown = action;
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SPIN -> SPIN;
			case STUN -> STUN;
			case NONE -> nymph.locomotion(test);
		});
	}

	/** Il a fait trois tours entiers : un fondu vers l'animation suivante les déferait à toute vitesse. */
	private int blend(HumblerNymphAction next) {
		if (next == HumblerNymphAction.SPIN) {
			return SNAPPY;
		}
		boolean unwinds = shown == HumblerNymphAction.SPIN && (next == HumblerNymphAction.NONE || spunTicks > FIRST_TURN);
		return unwinds ? 0 : SMOOTH;
	}

	/** Les jambes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<HumblerNymph> test) {
		if (!test.isMoving()) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / WALK_PACE, 0.6F, 2.0F));
		return WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
