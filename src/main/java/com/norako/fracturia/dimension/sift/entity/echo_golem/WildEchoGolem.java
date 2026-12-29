package com.norako.fracturia.dimension.sift.entity.echo_golem;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import com.norako.fracturia.dimension.sift.entity.singer.Singer;
import com.norako.fracturia.dimension.sift.entity.soul.WanderingSoul;
import com.norako.fracturia.dimension.sift.tide.SiftTide;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Echo Golem sauvage de l'Echo Den. Pacifique, il vit en petits groupes : il se promène, s'assoit, et danse avec les siens
 * pendant la Prospérité ou quand on joue la corne « Sing ». Les créatures hostiles n'approchent pas de lui.
 */
public final class WildEchoGolem extends PathfinderMob implements GeoEntity {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(WildEchoGolem.class, EntityDataSerializers.INT);

	/** Les golems à cette distance forment un groupe : ils dansent et plongent ensemble. */
	private static final double GROUP_RANGE = 16.0;
	/** Chacun réagit un peu après les autres, en ticks. */
	private static final int REACTION = 7;
	/** Il se promène à cette distance de l'endroit où il est apparu : le groupe reste ainsi réuni. */
	private static final int HOME_RADIUS = 14;

	/** Une chance sur tant, à chaque tick. */
	private static final int SIT_RARITY = 700;
	private static final int DANCE_RARITY = 2400;
	private static final int MIN_SIT = 200;
	private static final int MAX_SIT = 500;

	/** La corne : une âme à chacun de ces moments, puis dix minutes de repos. */
	private static final List<Integer> SOUL_TICKS = List.of(30, 60, 90);
	private static final int SOUL_COOLDOWN = 12000;

	/** Moment où il disparaît dans le sol pendant le plongeon, et où il en sort. */
	private static final int SUNK = 27;
	private static final int RISEN = 25;
	private static final int HIDING_TICKS = 600;
	/** Il ressort à cette distance, en blocs. */
	private static final float MIN_ESCAPE = 9.0F;
	private static final float MAX_ESCAPE = 16.0F;
	/** Moments de sa naissance : il commence à sortir du sol, puis attrape son cube. */
	private static final int BIRTH_RISING = 64;
	private static final int BIRTH_RISEN = 86;

	/** Combien vivent au même endroit, au plus : en surface et dans les grottes. */
	private static final int MAX_NEARBY = 8;
	private static final int MAX_IN_CAVES = 3;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation SIT_DOWN = RawAnimation.begin().thenPlayAndHold("sit_down");
	private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
	private static final RawAnimation GET_UP = RawAnimation.begin().thenPlayAndHold("get_up");
	private static final RawAnimation DANCE = RawAnimation.begin().thenPlayAndHold("dance");
	private static final RawAnimation DIVE = RawAnimation.begin().thenPlayAndHold("dive");
	private static final RawAnimation APPEAR = RawAnimation.begin().thenPlayAndHold("appear");
	private static final RawAnimation BORN = RawAnimation.begin().thenPlayAndHold("born");
	private static final int SMOOTH = 5;
	private static final float WALK_ANIMATION_SPEED = 1.4F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;
	private int sitTicks;
	/** L'action qui l'attend, et dans combien de ticks. */
	private EchoGolemAction next = EchoGolemAction.NONE;
	private int nextIn;
	/** Où en est la libération de ses âmes ; 0 s'il n'en libère pas. */
	private int soulClock;
	/** Moment (temps de jeu) où la corne pourra de nouveau lui faire libérer des âmes. */
	private long soulsReadyAt;
	private int hidingTicks;
	/** Direction dans laquelle son groupe s'éloigne sous terre. */
	private float escapeAngle;

	public WildEchoGolem(EntityType<? extends WildEchoGolem> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 40.0)
			.add(Attributes.MOVEMENT_SPEED, 0.125)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	/** Seulement dans l'Echo Den et ses grottes, sur le sol naturel du Sift. */
	public static boolean checkSpawnRules(EntityType<WildEchoGolem> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || level.getBiome(pos).is(FracturiaTags.ECHO_GOLEM_HOMES)
				&& SiftersSpawning.canSettle(WildEchoGolem.class, level, pos, MAX_NEARBY, MAX_IN_CAVES));
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		setHomeTo(blockPosition(), HOME_RADIUS);
		SpawnGroupData common = super.finalizeSpawn(level, difficulty, reason, group);
		if (reason != EntitySpawnReason.NATURAL || common != null) {
			return common;
		}
		// Le premier du groupe vient avec un Singer
		Singer.accompany(level.getLevel(), this);
		return new Group();
	}

	/** Ne sert qu'à reconnaître le premier golem d'un groupe. */
	private static final class Group implements SpawnGroupData {
	}

	/** Un Singer crée un golem, qui sort de terre à cet endroit. */
	public static void bear(ServerLevel level, Vec3 place, float yaw) {
		WildEchoGolem golem = FracturiaEntities.WILD_ECHO_GOLEM.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (golem == null) {
			return;
		}
		golem.snapTo(place.x, place.y, place.z, yaw, 0.0F);
		golem.setYBodyRot(yaw);
		golem.setYHeadRot(yaw);
		golem.finalizeSpawn(level, level.getCurrentDifficultyAt(golem.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
		golem.begin(EchoGolemAction.BORN);
		level.addFreshEntity(golem);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, EchoGolemAction.NONE.ordinal());
	}

	// ---- Actions

	public EchoGolemAction action() {
		return EchoGolemAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de l'action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	private void begin(EchoGolemAction action) {
		actionTicks = 0;
		getNavigation().stop();
		entityData.set(ACTION, action.ordinal());
	}

	/** Commence une action dans un instant, pour que le groupe ne bouge pas d'un seul bloc. */
	private void beginSoon(EchoGolemAction action) {
		next = action;
		nextIn = 1 + random.nextInt(REACTION);
	}

	/** Le client compte aussi les ticks de l'action, pour éteindre le cube au bon moment. */
	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (ACTION.equals(accessor) && level().isClientSide()) {
			actionTicks = 0;
		}
	}

	@Override
	public void aiStep() {
		if (isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level);
				tickSouls(level);
			}
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		if (nextIn > 0 && --nextIn == 0) {
			begin(next);
		}
		EchoGolemAction action = action();
		switch (action) {
			case NONE -> {
				if (random.nextInt(SIT_RARITY) == 0 && getNavigation().isDone() && onGround()) {
					begin(EchoGolemAction.SIT_DOWN);
				} else {
					danceWithTheTide(level);
				}
			}
			case SIT -> {
				if (--sitTicks <= 0) {
					begin(EchoGolemAction.GET_UP);
				}
			}
			case DIVE -> {
				if (actionTicks == SUNK) {
					playSound(SoundEvents.SCULK_BLOCK_SPREAD, 2.0F, 0.7F);
				}
				if (actionTicks >= SUNK) {
					scatterSouls(level);
				}
			}
			case UNDERGROUND -> {
				if (--hidingTicks <= 0) {
					comeBack(level);
				}
			}
			case APPEAR -> {
				if (actionTicks <= RISEN) {
					scatterSouls(level);
				}
			}
			case BORN -> {
				if (actionTicks >= BIRTH_RISING && actionTicks <= BIRTH_RISEN) {
					scatterSouls(level);
				}
				if (actionTicks == BIRTH_RISING) {
					playSound(SoundEvents.SCULK_BLOCK_SPREAD, 2.0F, 0.7F);
				} else if (actionTicks == BIRTH_RISEN) {
					playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 1.2F);
					level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + getBbHeight(), getZ(), 20, 0.4, 0.3, 0.4, 0.08);
				}
			}
			default -> {
			}
		}
		if (action.ticks() > 0 && action == action() && actionTicks >= action.ticks()) {
			finish(action);
		}
	}

	private void finish(EchoGolemAction action) {
		switch (action) {
			case SIT_DOWN -> {
				sitTicks = random.nextIntBetweenInclusive(MIN_SIT, MAX_SIT);
				begin(EchoGolemAction.SIT);
			}
			case DIVE -> {
				hidingTicks = HIDING_TICKS;
				begin(EchoGolemAction.UNDERGROUND);
			}
			default -> begin(EchoGolemAction.NONE);
		}
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != EchoGolemAction.NONE;
	}

	private void scatterSouls(ServerLevel level) {
		if (actionTicks % 2 == 0) {
			level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.1, getZ(), 4, 0.6, 0.1, 0.6, 0.03);
		}
	}

	private List<WildEchoGolem> group(ServerLevel level) {
		return level.getEntitiesOfClass(WildEchoGolem.class, getBoundingBox().inflate(GROUP_RANGE), golem -> golem.isAlive() && !golem.action().isHiding());
	}

	// ---- La danse et la corne

	private void danceWithTheTide(ServerLevel level) {
		if (level.dimension() == FracturiaDimensions.THE_SIFT && SiftTide.current(level) == SiftTide.PROSPERITY && random.nextInt(DANCE_RARITY) == 0) {
			group(level).forEach(WildEchoGolem::joinDance);
			level.getEntitiesOfClass(Singer.class, getBoundingBox().inflate(GROUP_RANGE)).forEach(Singer::joinDance);
		}
	}

	/** Il danse dès qu'il est libre. Un nouveau-né le fait aussitôt sorti de terre. */
	public void joinDance() {
		EchoGolemAction action = action();
		if (nextIn == 0 && (action == EchoGolemAction.NONE || action == EchoGolemAction.SIT)) {
			beginSoon(EchoGolemAction.DANCE);
		}
	}

	/** La corne « Sing » le fait danser. S'il est reposé, il libère aussi ses âmes. */
	void hearHorn() {
		joinDance();
		if (level().getGameTime() >= soulsReadyAt) {
			soulsReadyAt = level().getGameTime() + SOUL_COOLDOWN;
			soulClock = 1;
		}
	}

	private void tickSouls(ServerLevel level) {
		if (soulClock == 0) {
			return;
		}
		soulClock++;
		if (SOUL_TICKS.contains(soulClock)) {
			WanderingSoul soul = WanderingSoul.released(level, this, 1);
			soul.setPos(getX(), getY() + getBbHeight(), getZ());
			level.addFreshEntity(soul);
			level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + getBbHeight(), getZ(), 6, 0.3, 0.2, 0.3, 0.03);
			playSound(SoundEvents.SOUL_ESCAPE.value(), 1.0F, 1.2F);
		}
		if (soulClock >= SOUL_TICKS.getLast()) {
			soulClock = 0;
		}
	}

	// ---- La fuite sous terre

	/** Un coup effraie tout le groupe. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isSunk() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() != null) {
			flee(true, random.nextFloat() * Mth.TWO_PI);
			frighten(this, GROUP_RANGE);
		}
		return hurt;
	}

	/** Tous les golems autour plongent, et s'éloignent dans la même direction. */
	public static void frighten(LivingEntity victim, double range) {
		float angle = victim instanceof WildEchoGolem golem ? golem.escapeAngle : victim.getRandom().nextFloat() * Mth.TWO_PI;
		EchoRefuge.golemsAround(victim, range).stream().filter(golem -> golem != victim && !golem.action().isHiding()).forEach(golem -> golem.flee(false, angle));
	}

	private void flee(boolean struck, float angle) {
		escapeAngle = angle;
		soulClock = 0;
		if (struck) {
			nextIn = 0;
			begin(EchoGolemAction.DIVE);
		} else {
			beginSoon(EchoGolemAction.DIVE);
		}
	}

	/** Sous terre, tout entier. */
	private boolean isSunk() {
		EchoGolemAction action = action();
		return action == EchoGolemAction.UNDERGROUND || action == EchoGolemAction.DIVE && actionTicks > SUNK
			|| action == EchoGolemAction.BORN && actionTicks < BIRTH_RISEN;
	}

	/** Il ressort un peu plus loin, soigné. */
	private void comeBack(ServerLevel level) {
		EchoGolemBurrow.findExit(level, this, escapeAngle, MIN_ESCAPE, MAX_ESCAPE).ifPresent(exit -> {
			snapTo(exit.x, exit.y, exit.z, getYRot(), 0.0F);
			setHomeTo(blockPosition(), HOME_RADIUS);
		});
		setHealth(getMaxHealth());
		begin(EchoGolemAction.APPEAR);
		playSound(SoundEvents.SCULK_BLOCK_SPREAD, 2.0F, 0.7F);
	}

	@Override
	public boolean isPickable() {
		return super.isPickable() && !isSunk();
	}

	@Override
	public boolean isPushable() {
		return super.isPushable() && !isSunk();
	}

	@Override
	protected void doPush(Entity entity) {
		if (!isSunk()) {
			super.doPush(entity);
		}
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return super.canBeSeenAsEnemy() && !isSunk();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("SoulsReadyAt", soulsReadyAt);
		if (action() == EchoGolemAction.DIVE || action() == EchoGolemAction.UNDERGROUND) {
			output.putInt("HidingTicks", action() == EchoGolemAction.DIVE ? HIDING_TICKS : hidingTicks);
			output.putFloat("EscapeAngle", escapeAngle);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		soulsReadyAt = input.getLongOr("SoulsReadyAt", 0L);
		hidingTicks = input.getIntOr("HidingTicks", 0);
		escapeAngle = input.getFloatOr("EscapeAngle", 0.0F);
		if (hidingTicks > 0) {
			begin(EchoGolemAction.UNDERGROUND);
		}
	}

	// ---- Allure et sons

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	/** Seul son buste tourne vers ce qu'il regarde : ses pieds suivent au-delà. */
	@Override
	public int getMaxHeadYRot() {
		return 35;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return action().isHiding() ? null : SoundEvents.AMETHYST_BLOCK_CHIME;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.DECORATED_POT_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.DECORATED_POT_SHATTER;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.DEEPSLATE_STEP, 0.4F, 0.8F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<WildEchoGolem>("main", SMOOTH, WildEchoGolem::animate));
	}

	private static PlayState animate(AnimationTest<WildEchoGolem> test) {
		EchoGolemAction action = test.animatable().action();
		boolean walking = action == EchoGolemAction.NONE && test.isMoving();
		// Il sort du sol déjà enfoui : un fondu le montrerait debout un instant
		test.controller().setTransitionTicks(action == EchoGolemAction.APPEAR || action == EchoGolemAction.BORN ? 0 : SMOOTH);
		test.setControllerSpeed(walking ? WALK_ANIMATION_SPEED : 1.0F);
		return test.setAndContinue(switch (action) {
			case NONE -> walking ? WALK : IDLE;
			case SIT_DOWN -> SIT_DOWN;
			case SIT -> SIT;
			case GET_UP -> GET_UP;
			case DANCE -> DANCE;
			case DIVE, UNDERGROUND -> DIVE;
			case APPEAR -> APPEAR;
			case BORN -> BORN;
		});
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
