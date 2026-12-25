package com.norako.fracturia.dimension.sift.entity.sprout;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.SiftersBoost;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import com.norako.fracturia.dimension.sift.entity.pollinator.Pollinator;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Sprout : le soutien de la famille. Il flotte près des autres Sifters et les renforce par un lien de vie,
 * qui casse dès qu'on le touche. S'il meurt, ceux qui l'entourent s'enragent pour toujours.
 */
public final class Sprout extends Monster implements GeoEntity, SiftCreature {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Sprout.class, EntityDataSerializers.INT);
	/** Le Sifter au bout du faisceau, ou NOBODY. */
	private static final EntityDataAccessor<Integer> BEAM_TARGET = SynchedEntityData.defineId(Sprout.class, EntityDataSerializers.INT);
	private static final int NOBODY = -1;

	private static final double STROLL_SPEED = 0.8;
	private static final float SIGHT_RANGE = 24.0F;

	/** Hauteur à laquelle il flotte au-dessus du sol, et vitesse à laquelle il y revient. */
	private static final double HOVER_HEIGHT = 0.4;
	private static final double HOVER_FORCE = 0.02;
	private static final double HOVER_SEARCH = 6.0;
	/** Part de sa vitesse gagnée à chaque tick : c'est ce que l'air lui fait perdre. */
	private static final float ACCELERATION = 0.09F;

	/** Jusqu'où il cherche un Sifter à suivre, et jusqu'où va son lien. */
	private static final double ALLY_RANGE = 16.0;
	private static final double LINK_RANGE = 12.0;
	private static final double LINK_BREAK_RANGE = 16.0;
	/** Moment où le faisceau part (l'animation a deux ticks de retard chez le joueur), puis où il atteint le Sifter. */
	private static final int BEAM_SHOT = 24;
	private static final int BEAM_ARRIVAL = 28;
	/** Pause après un lien, qu'il se soit terminé seul ou qu'on l'ait cassé. */
	private static final int LINK_REST = 100;
	/** Un point de vie rendu tous les tant de ticks. */
	private static final int HEAL_INTERVAL = 10;

	/** Il poursuit sa cible jusqu'au moment où ses tentacules claquent. */
	private static final int WHIP_CHASE_END = 24;
	private static final int WHIP_HIT = 27;
	private static final double WHIP_CHASE_SPEED = 0.2;
	private static final double WHIP_STOP_DISTANCE = 2.2;
	private static final double WHIP_REACH = 3.6;
	private static final double WHIP_HEIGHT = 3.0;

	private static final double RAGE_RANGE = 12.0;
	private static final DustParticleOptions RAGE_DUST = new DustParticleOptions(0xB040FF, 2.0F);

	/** Combien vivent au même endroit, au plus : en surface, dans ses biomes préférés et dans les grottes. */
	private static final int MAX_NEARBY = 2;
	private static final int MAX_NEARBY_AT_HOME = 3;
	private static final int MAX_IN_CAVES = 1;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
	private static final RawAnimation WHIP = RawAnimation.begin().thenPlayAndHold("whip");
	private static final RawAnimation LINK_START = RawAnimation.begin().thenPlayAndHold("link_start");
	private static final RawAnimation LINK = RawAnimation.begin().thenLoop("link");
	private static final RawAnimation LINK_END = RawAnimation.begin().thenPlayAndHold("link_end");
	private static final RawAnimation ENRAGE = RawAnimation.begin().thenPlayAndHold("enrage");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	/** Fondu entre deux animations, en ticks. Ses actions partent presque aussitôt. */
	private static final int SMOOTH = 5;
	private static final int SNAPPY = 2;
	/** Vitesse réelle, en blocs par tick, à partir de laquelle il nage, et celle de l'animation. */
	private static final double FLY_THRESHOLD = 0.04;
	private static final float FLY_PACE = 0.14F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final LifeBeam beam = new LifeBeam();
	private int actionTicks;
	/** Celui qu'il aide, dès qu'il commence à charger. */
	private Mob ally;
	/** Le faisceau l'a atteint : il est renforcé. */
	private boolean linked;
	private int nextLink;
	private boolean whipChosen;

	public Sprout(EntityType<? extends Sprout> type, Level level) {
		super(type, level);
		xpReward = 5;
		moveControl = new FlyingMoveControl<>(this, 20, true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 22.0)
			.add(Attributes.ATTACK_DAMAGE, 4.0)
			.add(Attributes.ATTACK_KNOCKBACK, 0.8)
			.add(Attributes.MOVEMENT_SPEED, 0.14)
			.add(Attributes.FLYING_SPEED, 0.14)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	/** Il apparaît de jour comme de nuit, mais seulement sur le sol naturel du Sift : une base est à l'abri. */
	public static boolean checkSpawnRules(EntityType<Sprout> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || SiftersSpawning.canSettle(Sprout.class, level, pos, MAX_NEARBY, MAX_NEARBY_AT_HOME, MAX_IN_CAVES));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new SproutWhipGoal(this));
		goalSelector.addGoal(2, new SproutLinkGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, SproutAction.NONE.ordinal());
		entityData.define(BEAM_TARGET, NOBODY);
	}

	@Override
	public int souls() {
		return 5;
	}

	// ---- Vol

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	public void travel(Vec3 input) {
		travelFlying(input.normalize(), getSpeed() * ACCELERATION);
	}

	/** À l'arrêt, il redescend ou remonte doucement à sa hauteur habituelle. */
	private void hover() {
		if (!getNavigation().isDone()) {
			return;
		}
		Vec3 feet = position().add(0.0, 0.1, 0.0);
		double ground = level().clip(new ClipContext(feet, feet.subtract(0.0, HOVER_SEARCH, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getLocation().y;
		double gap = Mth.clamp(ground + HOVER_HEIGHT - getY(), -1.0, 1.0);
		setDeltaMovement(getDeltaMovement().add(0.0, gap * HOVER_FORCE, 0.0));
	}

	@Override
	protected void checkFallDamage(double movement, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public boolean onClimbable() {
		return false;
	}

	// ---- Actions

	public SproutAction action() {
		return SproutAction.values()[entityData.get(ACTION)];
	}

	private void begin(SproutAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			hover();
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		SproutAction action = action();
		if (action == SproutAction.NONE) {
			return;
		}
		actionTicks++;
		if (action == SproutAction.WHIP) {
			tickWhip(level);
		} else if (action.isLinking()) {
			tickLink(action);
		}
		if (action != action() || actionTicks < action.ticks()) {
			return;
		}
		if (action == SproutAction.LINK_START) {
			begin(SproutAction.LINK);
		} else if (action == SproutAction.LINK) {
			breakLink();
		} else {
			begin(SproutAction.NONE);
		}
	}

	/** Pendant ses actions, il ne décide plus de ses mouvements ni de son regard. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != SproutAction.NONE;
	}

	// ---- Lien de vie

	/** Le Sifter à suivre : d'abord ceux qui ont besoin d'aide, et parmi eux les Pollinators, puis le plus proche. */
	Mob findAlly() {
		return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(ALLY_RANGE), this::isPossibleAlly).stream()
			.min(Comparator.<Mob, Boolean>comparing(mob -> !needsHelp(mob))
				.thenComparing(mob -> !(mob instanceof Pollinator))
				.thenComparingDouble(this::distanceToSqr))
			.orElse(null);
	}

	/** Il n'aide pas les autres Sprouts, ni ceux qu'un autre Sprout aide déjà. */
	private boolean isPossibleAlly(Mob mob) {
		return mob.isAlive() && mob.is(FracturiaTags.SIFTERS) && !(mob instanceof Sprout) && !SiftersBoost.isLinked(mob) && distanceTo(mob) <= ALLY_RANGE;
	}

	private static boolean needsHelp(Mob mob) {
		return mob.getTarget() != null || mob.getHealth() < mob.getMaxHealth();
	}

	boolean canLink(Mob mob) {
		return tickCount >= nextLink && needsHelp(mob) && distanceTo(mob) <= LINK_RANGE && hasLineOfSight(mob);
	}

	void link(Mob mob) {
		ally = mob;
		turnTo(mob, 180.0F);
		begin(SproutAction.LINK_START);
		playSound(SoundEvents.BREEZE_INHALE, 1.0F, 0.7F);
	}

	private void tickLink(SproutAction action) {
		if (ally == null || !ally.isAlive() || distanceTo(ally) > LINK_BREAK_RANGE) {
			breakLink();
			return;
		}
		turnTo(ally, 15.0F);
		if (action == SproutAction.LINK_START) {
			if (actionTicks == BEAM_SHOT) {
				entityData.set(BEAM_TARGET, ally.getId());
				playSound(SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
			} else if (actionTicks == BEAM_ARRIVAL) {
				strengthen();
			}
		} else {
			if (actionTicks % HEAL_INTERVAL == 0) {
				ally.heal(1.0F);
			}
			if (actionTicks % 60 == 1) {
				playSound(SoundEvents.BEACON_AMBIENT, 1.0F, 1.5F);
			}
		}
	}

	/** Un autre Sprout a pu être plus rapide : un Sifter n'a qu'un lien à la fois. */
	private void strengthen() {
		if (SiftersBoost.isLinked(ally)) {
			breakLink();
			return;
		}
		SiftersBoost.link(ally);
		linked = true;
	}

	private void breakLink() {
		releaseAlly();
		nextLink = tickCount + SproutAction.LINK_END.ticks() + LINK_REST;
		begin(SproutAction.LINK_END);
		playSound(SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.6F);
	}

	private void releaseAlly() {
		if (linked) {
			SiftersBoost.unlink(ally);
			linked = false;
		}
		ally = null;
		entityData.set(BEAM_TARGET, NOBODY);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && action().isLinking()) {
			breakLink();
		}
		return hurt;
	}

	/** Mort ou déchargé, il ne laisse personne avec un lien sans fin. */
	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide()) {
			releaseAlly();
		}
		super.remove(reason);
	}

	// ---- Coup de fouet

	/** Pour cette fois, il frappe au lieu d'aider. */
	void chooseWhip() {
		whipChosen = true;
	}

	boolean wantsToWhip() {
		return whipChosen;
	}

	void whip(LivingEntity target) {
		whipChosen = false;
		nextLink = Math.max(nextLink, tickCount + SproutAction.WHIP.ticks() + LINK_REST / 2);
		turnTo(target, 180.0F);
		begin(SproutAction.WHIP);
	}

	private void tickWhip(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks == 2) {
			playSound(SoundEvents.BREEZE_CHARGE, 0.8F, 1.2F);
		} else if (actionTicks == WHIP_HIT - 3) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F);
		}
		if (target == null || !target.isAlive()) {
			return;
		}
		if (actionTicks < WHIP_CHASE_END) {
			turnTo(target, 10.0F);
			chase(target);
		} else if (actionTicks == WHIP_HIT) {
			lash(level, target);
		}
	}

	private void chase(LivingEntity target) {
		Vec3 way = target.position().add(0.0, HOVER_HEIGHT, 0.0).subtract(position());
		if (way.horizontalDistance() > WHIP_STOP_DISTANCE) {
			setDeltaMovement(way.normalize().scale(WHIP_CHASE_SPEED));
		}
	}

	/** La cible a pu s'écarter depuis le début du coup. */
	private void lash(ServerLevel level, LivingEntity target) {
		Vec3 way = target.position().subtract(position());
		boolean ahead = way.dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.0;
		if (ahead && way.horizontalDistance() <= WHIP_REACH && Math.abs(way.y) <= WHIP_HEIGHT && hasLineOfSight(target)) {
			doHurtTarget(level, target);
		}
	}

	/** Un coup arrêté par un bouclier l'étourdit. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == SproutAction.WHIP) {
			begin(SproutAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 1.0F, getVoicePitch());
		}
	}

	// ---- Rage

	/** En mourant, il enrage pour toujours les Sifters qui l'entourent, autres Sprouts compris. */
	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!(level() instanceof ServerLevel level) || !dead) {
			return;
		}
		releaseAlly();
		begin(SproutAction.NONE);
		playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.7F);
		level.sendParticles(RAGE_DUST, getX(), getY(0.75), getZ(), 60, 1.0, 1.0, 1.0, 0.0);
		for (Mob sifter : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(RAGE_RANGE), mob -> mob != this && mob.isAlive() && mob.is(FracturiaTags.SIFTERS) && distanceTo(mob) <= RAGE_RANGE)) {
			SiftersBoost.enrage(sifter);
			level.sendParticles(RAGE_DUST, sifter.getX(), sifter.getY(0.5), sifter.getZ(), 20, 0.4, 0.4, 0.4, 0.0);
		}
	}

	/** La rage le prend : il lâche ce qu'il faisait. */
	public void becomeEnraged() {
		releaseAlly();
		begin(SproutAction.ENRAGE);
		playSound(SoundEvents.SNIFFER_HURT, 1.5F, 0.6F);
	}

	// ---- Allure et sons

	private void turnTo(Entity target, float maxTurn) {
		float wanted = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		float yaw = Mth.approachDegrees(yBodyRot, wanted, maxTurn);
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	/** Toute sa tête est son corps : il tourne d'un bloc. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.4F;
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
	}

	// ---- Chez le joueur

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			beam.tick(level().getEntity(entityData.get(BEAM_TARGET)));
		}
	}

	public LifeBeam beam() {
		return beam;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Sprout>("main", SMOOTH, Sprout::animate));
	}

	private static PlayState animate(AnimationTest<Sprout> test) {
		Sprout sprout = test.animatable();
		SproutAction action = sprout.action();
		test.controller().setTransitionTicks(action == SproutAction.NONE || action == SproutAction.STUN ? SMOOTH : SNAPPY);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case WHIP -> WHIP;
			case LINK_START -> LINK_START;
			case LINK -> LINK;
			case LINK_END -> LINK_END;
			case ENRAGE -> ENRAGE;
			case STUN -> STUN;
			case NONE -> sprout.gait(test);
		});
	}

	/** Il nage plus ou moins vite selon la vitesse réelle. */
	private RawAnimation gait(AnimationTest<Sprout> test) {
		double pace = Math.hypot(getX() - xo, getZ() - zo);
		if (pace < FLY_THRESHOLD) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp((float) pace / FLY_PACE, 0.8F, 1.8F));
		return FLY;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
