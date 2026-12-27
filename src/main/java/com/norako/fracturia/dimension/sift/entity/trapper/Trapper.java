package com.norako.fracturia.dimension.sift.entity.trapper;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.Sculker;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Trapper : de loin, il enferme sa cible entre des piliers magiques ; de près, il la griffe deux fois puis file en arrière.
 * Un bouclier arrête ses griffes et l'étourdit.
 */
public final class Trapper extends Monster implements GeoEntity, Sculker {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Trapper.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.65;
	private static final float SIGHT_RANGE = 24.0F;

	/** Moment où ses griffes s'abattent et où les piliers sortent (l'animation a deux ticks de retard chez le joueur). */
	private static final int SUMMON = 16;

	/** Swipe Escape : ses deux coups, puis le début de sa fuite, en ticks. */
	private static final int FIRST_SWIPE = 8;
	private static final int SECOND_SWIPE = 14;
	private static final int DASH = 18;
	/** Chemin parcouru à chaque tick de sa fuite : 5 blocs en tout. */
	private static final double[] DASH_STEPS = {1.5, 1.2, 0.9, 0.7, 0.4, 0.3};
	/** Il ne saute pas dans un trou plus profond que ça. */
	private static final int MAX_FALL = 3;

	private static final double CLAW_REACH = 2.5;
	/** Ses griffes touchent ce qui est devant lui : 0,3 donne un peu plus de 70 degrés de chaque côté. */
	private static final double CLAW_ARC = 0.3;
	/** Le premier coup pousse peu, pour que le second porte aussi. */
	private static final double FIRST_KNOCKBACK = 0.1;
	private static final double SECOND_KNOCKBACK = 0.45;
	/** Il suit un peu sa cible entre les deux coups, sans lui rentrer dedans. */
	private static final double LUNGE_SPEED = 0.12;
	private static final double LUNGE_STOP = 1.4;

	private static final DustParticleOptions PINK_SPARK = new DustParticleOptions(0xFF7CCD, 1.0F);
	private static final DustParticleOptions MINT_SPARK = new DustParticleOptions(0xAAFAE8, 1.0F);

	/** Ses deux biomes : l'un en surface, l'autre sous terre. */
	private static final Identifier SURFACE_HOME = Fracturia.id("humbler_huskland");
	private static final Identifier CAVE_HOME = Fracturia.id("lullaby_cave");
	/** Combien vivent au même endroit, au plus. */
	private static final int MAX_NEARBY = 2;
	/** Dans les biomes chauds, il est seul, et une seule tentative sur ce nombre réussit. */
	private static final int RARE = 15;
	/** Dans les autres grottes, il reste près du Sculk : jusqu'à cette distance, en blocs, à l'horizontale et à la verticale. */
	private static final int SCULK_RANGE = 6;
	private static final int SCULK_HEIGHT = 3;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN_AGGRESSIVE = RawAnimation.begin().thenLoop("run_aggressive");
	private static final RawAnimation SNARE_ATTACK = RawAnimation.begin().thenPlayAndHold("snare_attack");
	private static final RawAnimation SWIPE_ESCAPE = RawAnimation.begin().thenPlayAndHold("swipe_escape");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 2;
	/** Vitesses réelles, en blocs par tick, auxquelles les pieds collent au sol. */
	private static final float WALK_PACE = 0.095F;
	private static final float RUN_PACE = 0.33F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public Trapper(EntityType<? extends Trapper> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 28.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.ATTACK_DAMAGE, 4.0)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	public static boolean checkSpawnRules(EntityType<Trapper> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || isAtHome(level, pos, random));
	}

	/** Chez lui en surface et dans sa grotte ; ailleurs sous terre, près du Sculk ; et très rarement dans les biomes chauds. */
	private static boolean isAtHome(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
		Holder<Biome> biome = level.getBiome(pos);
		int maxSurface = 0;
		if (biome.is(SURFACE_HOME)) {
			maxSurface = MAX_NEARBY;
		} else if (biome.is(FracturiaTags.WARM_SIFT) && random.nextInt(RARE) == 0) {
			maxSurface = 1;
		}
		return SiftersSpawning.canSettle(Trapper.class, level, pos, maxSurface, MAX_NEARBY)
			&& (maxSurface > 0 || biome.is(CAVE_HOME) || isNearSculk(level, pos));
	}

	private static boolean isNearSculk(ServerLevelAccessor level, BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-SCULK_RANGE, -SCULK_HEIGHT, -SCULK_RANGE), pos.offset(SCULK_RANGE, SCULK_HEIGHT, SCULK_RANGE))) {
			if (level.hasChunkAt(near) && level.getBlockState(near).is(Blocks.SCULK)) {
				return true;
			}
		}
		return false;
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new TrapperAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, TrapperAction.NONE.ordinal());
	}

	@Override
	public int souls() {
		return 6;
	}

	// ---- Actions

	public TrapperAction action() {
		return TrapperAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de son action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	private void begin(TrapperAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void summonPillars(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(TrapperAction.SNARE_ATTACK);
		playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 0.9F, 1.7F);
	}

	void swipe(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(TrapperAction.SWIPE_ESCAPE);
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
		if (action() != TrapperAction.NONE && isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level);
			}
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		switch (action()) {
			case SNARE_ATTACK -> tickSnare(level);
			case SWIPE_ESCAPE -> tickSwipe(level);
			default -> {
			}
		}
		if (actionTicks >= action().ticks()) {
			begin(TrapperAction.NONE);
		}
	}

	/** Les piliers sortent autour de l'endroit où est sa cible au moment où il abat ses griffes. */
	private void tickSnare(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target == null) {
			return;
		}
		if (actionTicks <= SUMMON) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == SUMMON) {
			playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.5F);
			PillarCircle.summon(level, this, target.position());
		}
	}

	private void tickSwipe(ServerLevel level) {
		if (actionTicks < SECOND_SWIPE) {
			lunge();
		}
		if (actionTicks == FIRST_SWIPE) {
			claw(level, FIRST_KNOCKBACK);
		} else if (actionTicks == SECOND_SWIPE) {
			claw(level, SECOND_KNOCKBACK);
		} else if (actionTicks >= DASH && actionTicks < DASH + DASH_STEPS.length) {
			dash(level, actionTicks - DASH);
		}
	}

	private void lunge() {
		LivingEntity target = getTarget();
		if (target == null) {
			return;
		}
		turnTo(target, 12.0F);
		if (distanceTo(target) > LUNGE_STOP) {
			Vec3 step = Vec3.directionFromRotation(0.0F, yBodyRot).scale(LUNGE_SPEED);
			setDeltaMovement(step.x, getDeltaMovement().y, step.z);
		}
	}

	/** Griffe tout ce qui est devant lui, sauf les créatures du Sift. Un bouclier l'arrête net. */
	private void claw(ServerLevel level, double knockback) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.3F);
		AABB around = getBoundingBox().inflate(CLAW_REACH, 0.5, CLAW_REACH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::canClaw)) {
			if (actionTicks == SECOND_SWIPE && victim.getLastHurtByMob() == this) {
				// Sinon, la protection qui suit le premier coup annulerait toujours le second
				victim.damageCooldownTime = 0;
			}
			if (doHurtTarget(level, victim)) {
				victim.push(position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(knockback));
				victim.syncVelocity = true;
				level.sendParticles(PINK_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 8, 0.3, 0.35, 0.3, 0.0);
				level.sendParticles(MINT_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 4, 0.3, 0.35, 0.3, 0.0);
			}
			if (action() != TrapperAction.SWIPE_ESCAPE) {
				return;
			}
		}
	}

	private boolean canClaw(LivingEntity victim) {
		if (victim == this || victim instanceof SiftCreature || !victim.isAlive() || victim.isSpectator()) {
			return false;
		}
		AABB box = victim.getBoundingBox();
		double x = Mth.clamp(getX(), box.minX, box.maxX) - getX();
		double z = Mth.clamp(getZ(), box.minZ, box.maxZ) - getZ();
		Vec3 toward = position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize();
		return x * x + z * z <= CLAW_REACH * CLAW_REACH
			&& toward.dot(Vec3.directionFromRotation(0.0F, yBodyRot)) >= CLAW_ARC
			&& hasLineOfSight(victim);
	}

	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == TrapperAction.SWIPE_ESCAPE) {
			begin(TrapperAction.STUN);
			playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 1.2F, 0.9F);
		}
	}

	/** Il file en arrière, et laisse une image rose de lui à chaque pas. Il s'arrête au bord du vide. */
	private void dash(ServerLevel level, int step) {
		if (step == 0) {
			playSound(SoundEvents.BREEZE_JUMP, 0.9F, 1.4F);
		}
		Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-DASH_STEPS[step]);
		if (!hasGround(level, position().add(back))) {
			setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
			return;
		}
		TrapperAfterimage.leave(level, this);
		level.sendParticles(PINK_SPARK, getX(), getY(0.5), getZ(), 4, 0.25, 0.4, 0.25, 0.0);
		setDeltaMovement(back.x, getDeltaMovement().y, back.z);
	}

	private boolean hasGround(ServerLevel level, Vec3 at) {
		AABB below = getBoundingBox().move(position().vectorTo(at)).expandTowards(0.0, -MAX_FALL, 0.0);
		return !level.noCollision(this, below);
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != TrapperAction.NONE;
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
		return super.getVoicePitch() * 1.3F;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOOL_STEP, 0.3F, 1.2F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Trapper>("main", SMOOTH, Trapper::animate));
	}

	private static PlayState animate(AnimationTest<Trapper> test) {
		Trapper trapper = test.animatable();
		TrapperAction action = trapper.action();
		boolean attacking = action == TrapperAction.SNARE_ATTACK || action == TrapperAction.SWIPE_ESCAPE;
		test.controller().setTransitionTicks(attacking ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SNARE_ATTACK -> SNARE_ATTACK;
			case SWIPE_ESCAPE -> SWIPE_ESCAPE;
			case STUN -> STUN;
			case NONE -> trapper.locomotion(test);
		});
	}

	/** Les jambes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<Trapper> test) {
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
