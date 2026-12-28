package com.norako.fracturia.dimension.sift.entity.monarch;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.Sculker;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Ce que le Monarch et son Echo ont en commun : le corps, l'allure, les attaques et les animations. */
public abstract class MonarchBody extends Monster implements GeoEntity, Sculker {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(MonarchBody.class, EntityDataSerializers.INT);

	private static final float SIGHT_RANGE = 40.0F;
	/** Pendant son Calamity Combo, il récupère entre ces deux ticks : chaque coup reçu fait plus mal. */
	private static final int RECOVERY_START = 65;
	private static final int RECOVERY_END = 105;
	private static final float HELPLESS_DAMAGE = 1.5F;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation SPAWN = RawAnimation.begin().thenPlayAndHold("spawn");
	private static final RawAnimation SUMMON = RawAnimation.begin().thenPlayAndHold("summon_sculkers");
	private static final RawAnimation ECHO = RawAnimation.begin().thenPlayAndHold("monarch_echo");
	private static final RawAnimation EMERGE = RawAnimation.begin().thenPlayAndHold("echo_emerge");
	private static final RawAnimation HEEL_STOMP = RawAnimation.begin().thenPlayAndHold("heel_stomp");
	private static final RawAnimation DASH_STRIKE = RawAnimation.begin().thenPlayAndHold("dash_strike");
	private static final RawAnimation HOVER_LOOP = RawAnimation.begin().thenPlayAndHold("hover_loop");
	private static final RawAnimation CALAMITY_COMBO = RawAnimation.begin().thenPlayAndHold("calamity_combo");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation DIE = RawAnimation.begin().thenPlayAndHold("die");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 5;
	private static final int SNAPPY = 2;
	/** Vitesse réelle, en blocs par tick, à laquelle ses pieds collent au sol. */
	private static final float WALK_PACE = 0.09F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final MonarchAttacks attacks = new MonarchAttacks(this);
	private final MonarchBossBar bossBar;
	private int actionTicks;

	protected MonarchBody(EntityType<? extends MonarchBody> type, Level level, MonarchBossBar.Look bar) {
		super(type, level);
		bossBar = new MonarchBossBar(this, bar);
	}

	protected static AttributeSupplier.Builder attributes(double health) {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, health)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.STEP_HEIGHT, 1.5)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MonarchFightGoal(this));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, MonarchAction.NONE.ordinal());
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	/** Ses âmes sortent à la fin de sa mort, pas au dernier coup. */
	@Override
	public int souls() {
		return 0;
	}

	/** Force de ses coups : 1 pour le Monarch. */
	abstract float power();

	/** Celui que ses coups soignent. */
	abstract @Nullable MonarchBody healed();

	/** L'autre, quand ils se battent à deux. */
	abstract @Nullable MonarchBody partner();

	/** Vrai s'il s'apprête à faire autre chose qu'attaquer. */
	boolean hasOtherPlans() {
		return false;
	}

	// ---- Actions

	public MonarchAction action() {
		return MonarchAction.values()[entityData.get(ACTION)];
	}

	public int actionTicks() {
		return actionTicks;
	}

	/** Temps écoulé depuis le début de son action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	void begin(MonarchAction action) {
		actionTicks = 0;
		attacks.reset();
		entityData.set(ACTION, action.ordinal());
	}

	void attack(MonarchAction action, LivingEntity target) {
		turnTo(target, 180.0F);
		begin(action);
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
		MonarchAction action = action();
		if (action != MonarchAction.NONE && isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level, action);
				if (action() == action && actionTicks >= action.ticks()) {
					begin(MonarchAction.NONE);
				}
			}
		}
		super.aiStep();
	}

	protected void tickAction(ServerLevel level, MonarchAction action) {
		if (action.isAttack()) {
			attacks.tick(level, action, actionTicks);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level && !isRemoved()) {
			if (showsBar()) {
				bossBar.tick(level);
			}
			if (isAlive()) {
				tickServer(level);
			}
		}
	}

	protected void tickServer(ServerLevel level) {
	}

	protected boolean showsBar() {
		return true;
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != MonarchAction.NONE;
	}

	void stun() {
		begin(MonarchAction.STUN);
		setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
		playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 3.0F, 0.5F);
	}

	/** Seul le Dash Strike s'arrête sur un bouclier. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == MonarchAction.DASH_STRIKE && source.getDirectEntity() == this) {
			stun();
		}
	}

	// ---- Coups reçus

	private boolean isHelpless() {
		return action() == MonarchAction.STUN
			|| action() == MonarchAction.CALAMITY_COMBO && actionTicks >= RECOVERY_START && actionTicks < RECOVERY_END;
	}

	/** Vrai tant que rien ne peut l'atteindre. */
	protected boolean isUntouchable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean always = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
		if (!always && (isUntouchable() || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.getEntity() instanceof SiftCreature)) {
			return false;
		}
		return super.hurtServer(level, source, isHelpless() ? damage * HELPLESS_DAMAGE : damage);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	// ---- Mort

	@Override
	protected void tickDeath() {
		deathTime++;
		actionTicks++;
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (action() != MonarchAction.DEATH) {
			begin(MonarchAction.DEATH);
			setDeltaMovement(Vec3.ZERO);
		}
		tickDying(level, actionTicks);
		if (actionTicks >= MonarchAction.DEATH.ticks()) {
			remove(RemovalReason.KILLED);
		}
	}

	protected void tickDying(ServerLevel level, int ticks) {
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide()) {
			bossBar.close();
		}
		super.remove(reason);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bossBar.hide(player);
	}

	// ---- Allure et sons

	Vec3 ahead() {
		return Vec3.directionFromRotation(0.0F, yBodyRot);
	}

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	void turnTo(LivingEntity target, float maxTurn) {
		float wanted = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		face(Mth.approachDegrees(yBodyRot, wanted, maxTurn));
	}

	void face(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.WARDEN_LISTENING;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PHANTOM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WARDEN_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 3.0F;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.6F;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WARDEN_STEP, 1.5F, 1.2F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<MonarchBody>("main", SMOOTH, MonarchBody::animate));
	}

	private static PlayState animate(AnimationTest<MonarchBody> test) {
		MonarchBody monarch = test.animatable();
		MonarchAction action = monarch.action();
		test.controller().setTransitionTicks(switch (action) {
			case SPAWN, EMERGE -> 0;
			case NONE, STUN -> SMOOTH;
			default -> SNAPPY;
		});
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SPAWN -> SPAWN;
			case SUMMON -> SUMMON;
			case ECHO -> ECHO;
			case EMERGE -> EMERGE;
			case HEEL_STOMP -> HEEL_STOMP;
			case DASH_STRIKE -> DASH_STRIKE;
			case HOVER_LOOP -> HOVER_LOOP;
			case CALAMITY_COMBO -> CALAMITY_COMBO;
			case STUN -> STUN;
			case DEATH -> DIE;
			case NONE -> monarch.locomotion(test);
		});
	}

	/** Les jambes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<MonarchBody> test) {
		if (!test.isMoving()) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / WALK_PACE, 0.6F, 1.8F));
		return WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
