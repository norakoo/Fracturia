package com.norako.fracturia.dimension.sift.entity.humbler_mite;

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
import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.core.BlockPos;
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

/**
 * Humbler Mite : il fonce sur sa cible, gonfle et explose en laissant un nuage de spores. Il explose aussi à sa mort.
 * Le frapper pendant qu'il gonfle annule l'explosion et l'étourdit.
 */
public final class HumblerMite extends Monster implements GeoEntity, Humbler {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HumblerMite.class, EntityDataSerializers.INT);

	private static final double STROLL_SPEED = 0.7;
	private static final float SIGHT_RANGE = 20.0F;

	/** Le seul biome où il vit aussi en surface. */
	private static final Identifier HOME = Fracturia.id("fungal_sporefields");
	/** Combien vivent au même endroit, au plus : à la surface de ce biome, et dans les grottes. */
	private static final int MAX_NEARBY_AT_HOME = 6;
	private static final int MAX_IN_CAVES = 5;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation SWELL = RawAnimation.begin().thenPlayAndHold("attack");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 1;
	/** Vitesse réelle, en blocs par tick, à laquelle les pattes collent au sol. */
	private static final float WALK_PACE = 0.068F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;

	public HumblerMite(EntityType<? extends HumblerMite> type, Level level) {
		super(type, level);
		xpReward = 3;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 10.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Sous terre dans tout le Sift, et à la surface des Fungal Sporefields. */
	public static boolean checkSpawnRules(EntityType<HumblerMite> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL
				|| SiftersSpawning.canSettle(HumblerMite.class, level, pos, level.getBiome(pos).is(HOME) ? MAX_NEARBY_AT_HOME : 0, MAX_IN_CAVES));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new HumblerMiteChargeGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HumblerMiteAction.NONE.ordinal());
	}

	/** Une Mite projetée par un Humbler Burrower ne vaut rien : on ne peut pas récolter des âmes sans fin. */
	@Override
	public int souls() {
		return isThrown() ? 0 : 3;
	}

	private boolean isThrown() {
		return hasAttached(FracturiaAttachments.SUMMONED_AT);
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return !isThrown() && super.causeFallDamage(distance, multiplier, source);
	}

	// ---- Actions

	public HumblerMiteAction action() {
		return HumblerMiteAction.values()[entityData.get(ACTION)];
	}

	private void begin(HumblerMiteAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (ACTION.equals(data) && level().isClientSide()) {
			actionTicks = 0;
		}
	}

	void swell() {
		if (action() == HumblerMiteAction.NONE) {
			begin(HumblerMiteAction.SWELL);
			playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 1.3F);
			playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F, 0.7F);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() && action() != HumblerMiteAction.NONE) {
			actionTicks++;
		}
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		if (!isRemoved()) {
			super.aiStep();
		}
	}

	private void tickAction(ServerLevel level) {
		HumblerMiteAction action = action();
		if (action == HumblerMiteAction.NONE) {
			return;
		}
		LivingEntity target = getTarget();
		if (action == HumblerMiteAction.SWELL && target != null) {
			turnTo(target);
		}
		if (++actionTicks < action.ticks()) {
			return;
		}
		if (action == HumblerMiteAction.SWELL) {
			MiteBlast.explode(level, this);
			discard();
		} else {
			begin(HumblerMiteAction.NONE);
		}
	}

	/** Un coup qui ne le tue pas pendant qu'il gonfle annule son explosion. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() != null && action() == HumblerMiteAction.SWELL) {
			begin(HumblerMiteAction.STUN);
			playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.0F, 1.3F);
		}
		return hurt;
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != HumblerMiteAction.NONE;
	}

	// ---- Mort

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!level().isClientSide() && dead && action() != HumblerMiteAction.DEATH) {
			begin(HumblerMiteAction.DEATH);
			playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 1.6F);
		}
	}

	@Override
	protected void tickDeath() {
		deathTime++;
		if (level() instanceof ServerLevel level && ++actionTicks >= HumblerMiteAction.DEATH.ticks()) {
			MiteBlast.explode(level, this);
			remove(RemovalReason.KILLED);
		}
	}

	// ---- Allure et sons

	/** De 0 à 1 : à quel point il blanchit. Il clignote de plus en plus vite avant d'exploser. */
	public float flash(float partialTick) {
		HumblerMiteAction action = action();
		if (action != HumblerMiteAction.SWELL && action != HumblerMiteAction.DEATH) {
			return 0.0F;
		}
		float seconds = (actionTicks + partialTick) / 20.0F;
		float progress = Mth.clamp((actionTicks + partialTick) / action.ticks(), 0.0F, 1.0F);
		float blink = 0.5F + 0.5F * Mth.sin(Mth.TWO_PI * (1.5F * seconds + 3.2F * seconds * seconds) - 1.6F);
		return Math.min(0.9F, 0.75F * progress * blink + (progress > 0.9F ? 0.4F : 0.0F));
	}

	/** Sa tête ne tourne presque pas : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	private void turnTo(LivingEntity target) {
		float wanted = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		float yaw = Mth.approachDegrees(yBodyRot, wanted, 12.0F);
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.8F;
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
		playSound(SoundEvents.ENDERMITE_STEP, 0.3F, 0.8F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<HumblerMite>("main", SMOOTH, HumblerMite::animate));
	}

	private static PlayState animate(AnimationTest<HumblerMite> test) {
		HumblerMite mite = test.animatable();
		HumblerMiteAction action = mite.action();
		boolean explosive = action == HumblerMiteAction.SWELL || action == HumblerMiteAction.DEATH;
		test.controller().setTransitionTicks(explosive ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SWELL -> SWELL;
			case STUN -> STUN;
			case DEATH -> DEATH;
			case NONE -> mite.locomotion(test);
		});
	}

	/** Les pattes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<HumblerMite> test) {
		if (!test.isMoving()) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp(walkAnimation.speed() / 4.0F / WALK_PACE, 0.7F, 2.2F));
		return WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
