package com.norako.fracturia.dimension.sift.entity.harmonizer;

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
import com.norako.fracturia.dimension.sift.entity.sprout.LifeBeam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Harmonizer, le mini-boss des Sifters. Il renforce plusieurs Sifters à la fois, en invoque d'autres en rugissant,
 * attire les joueurs vers une orbe avant de cogner le sol, et enrage toute la famille quand il meurt.
 */
public final class Harmonizer extends Monster implements GeoEntity, SiftCreature {
	/** Son modèle est agrandi d'autant pour mesurer 6 blocs. */
	public static final float SCALE = 1.3F;

	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Harmonizer.class, EntityDataSerializers.INT);
	/** Combien de Sifters sortent du sol pendant ce cri. */
	private static final EntityDataAccessor<Integer> SUMMONS = SynchedEntityData.defineId(Harmonizer.class, EntityDataSerializers.INT);
	/** Le Sifter au bout de chaque faisceau, ou NOBODY. */
	private static final List<EntityDataAccessor<Integer>> BEAM_TARGETS = new ArrayList<>();
	private static final int NOBODY = -1;

	static {
		for (int slot = 0; slot < HarmonizerLinks.MAX; slot++) {
			BEAM_TARGETS.add(SynchedEntityData.defineId(Harmonizer.class, EntityDataSerializers.INT));
		}
	}

	private static final float SIGHT_RANGE = 40.0F;
	private static final double STROLL_SPEED = 0.7;
	/** Un joueur à moins de cette distance l'empêche de disparaître tout seul. */
	private static final double DESPAWN_DISTANCE = 96.0;

	/** Hauteur à laquelle il flotte au-dessus du sol, et vitesse à laquelle il y revient. */
	private static final double HOVER_HEIGHT = 0.3;
	private static final double HOVER_FORCE = 0.02;
	private static final double HOVER_SEARCH = 8.0;
	/** Part de sa vitesse gagnée à chaque tick : c'est ce que l'air lui fait perdre. */
	private static final float ACCELERATION = 0.09F;

	/**
	 * Moments forts de ses attaques, en ticks. L'animation a deux ticks de retard chez le joueur :
	 * ils sont décalés d'autant.
	 */
	private static final int TENTACLE_AIM_END = 20;
	private static final int TENTACLE_HIT = 26;
	private static final double TENTACLE_REACH = 5.5;
	private static final double TENTACLE_HEIGHT = 5.0;

	private static final int BEAM_SHOT = 28;
	private static final int BEAM_ARRIVAL = 33;

	private static final int CRY_START = 24;
	private static final int CRY_WAVE_END = 38;
	private static final float CRY_DAMAGE = 6.0F;
	/** Rayon de l'onde du cri à son départ, et ce qu'elle gagne à chaque tick. */
	private static final double CRY_WAVE_START = 1.2;
	private static final double CRY_WAVE_SPEED = 0.55;

	private static final int SLAM = 88;
	private static final float SLAM_DAMAGE = 14.0F;
	private static final double SLAM_RADIUS = 4.5;

	private static final int BURST = 96;
	private static final double RAGE_RANGE = 16.0;
	private static final DustParticleOptions RAGE_DUST = new DustParticleOptions(0xB040FF, 2.0F);

	/** Hauteur d'où partent ses faisceaux, en blocs : au milieu de ses tentacules, plus haut quand il s'ouvre. */
	private static final float BEAM_HEIGHT = 3.9F;
	private static final float BEAM_HEIGHT_OPEN = 4.6F;
	private static final float BEAM_WIDTH = 1.7F;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
	private static final RawAnimation TENTACLE = RawAnimation.begin().thenPlayAndHold("tentacle");
	private static final RawAnimation LINK_START = RawAnimation.begin().thenPlayAndHold("link_start");
	private static final RawAnimation LINK = RawAnimation.begin().thenLoop("link");
	private static final RawAnimation LINK_BREAK = RawAnimation.begin().thenPlayAndHold("link_break");
	private static final RawAnimation SUMMON = RawAnimation.begin().thenPlayAndHold("summon");
	private static final RawAnimation VORTEX = RawAnimation.begin().thenPlayAndHold("vortex");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	/** Fondu entre deux animations, en ticks. Ses actions partent presque aussitôt. */
	private static final int SMOOTH = 6;
	private static final int SNAPPY = 2;
	/** Vitesse réelle, en blocs par tick, à partir de laquelle il nage, et celle de l'animation. */
	private static final double FLY_THRESHOLD = 0.04;
	private static final float FLY_PACE = 0.16F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final HarmonizerLinks links = new HarmonizerLinks(this);
	private final HarmonizerBossBar bossBar = new HarmonizerBossBar(this);
	private final HarmonizerVortex vortex = new HarmonizerVortex(this);
	private final List<LifeBeam> beams = new ArrayList<>();
	/** Ceux que l'onde du cri a déjà touchés. */
	private final Set<Entity> shaken = new HashSet<>();
	private List<Vec3> rifts = List.of();
	private int actionTicks;
	private float beamHeight = BEAM_HEIGHT;

	public Harmonizer(EntityType<? extends Harmonizer> type, Level level) {
		super(type, level);
		xpReward = 50;
		moveControl = new FlyingMoveControl<>(this, 20, true);
		for (int slot = 0; slot < HarmonizerLinks.MAX; slot++) {
			beams.add(new LifeBeam(BEAM_WIDTH));
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 150.0)
			.add(Attributes.ATTACK_DAMAGE, 10.0)
			.add(Attributes.ATTACK_KNOCKBACK, 1.5)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.MOVEMENT_SPEED, 0.17)
			.add(Attributes.FLYING_SPEED, 0.17)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new HarmonizerFightGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HarmonizerAction.NONE.ordinal());
		entityData.define(SUMMONS, 0);
		BEAM_TARGETS.forEach(target -> entityData.define(target, NOBODY));
	}

	@Override
	public int souls() {
		return 15;
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return distanceSquared > DESPAWN_DISTANCE * DESPAWN_DISTANCE;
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
		if (getNavigation().isDone()) {
			double gap = Mth.clamp(groundHeight() + HOVER_HEIGHT - getY(), -1.0, 1.0);
			setDeltaMovement(getDeltaMovement().add(0.0, gap * HOVER_FORCE, 0.0));
		}
	}

	/** Hauteur du sol sous lui, dans le monde. */
	public double groundHeight() {
		Vec3 feet = position().add(0.0, 0.1, 0.0);
		return level().clip(new ClipContext(feet, feet.subtract(0.0, HOVER_SEARCH, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getLocation().y;
	}

	@Override
	protected void checkFallDamage(double movement, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public boolean onClimbable() {
		return false;
	}

	// ---- Actions

	public HarmonizerAction action() {
		return HarmonizerAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de l'action en cours. */
	public int actionTicks() {
		return actionTicks;
	}

	private void begin(HarmonizerAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (ACTION.equals(data) && level().isClientSide()) {
			actionTicks = 0;
			rifts = List.of();
		}
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			hover();
			if (links.tick() && action() == HarmonizerAction.NONE) {
				begin(HarmonizerAction.LINK_BREAK);
				playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 1.2F);
			}
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		HarmonizerAction action = action();
		if (action == HarmonizerAction.NONE) {
			return;
		}
		actionTicks++;
		switch (action) {
			case TENTACLE -> tickTentacle(level);
			case LINK_START -> tickLinkStart();
			case SUMMON -> tickSummon(level);
			case VORTEX -> tickVortex(level);
			default -> {
			}
		}
		if (action == action() && actionTicks >= action.ticks()) {
			begin(action == HarmonizerAction.LINK_START ? HarmonizerAction.LINK : HarmonizerAction.NONE);
		}
	}

	/** Pendant ses actions, il ne décide plus de ses mouvements ni de son regard. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != HarmonizerAction.NONE;
	}

	// ---- Tentacule

	void strike(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(HarmonizerAction.TENTACLE);
		playSound(SoundEvents.BREEZE_CHARGE, 1.5F, 0.6F);
	}

	private void tickTentacle(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null && actionTicks < TENTACLE_AIM_END) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == TENTACLE_HIT - 4) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
		} else if (actionTicks == TENTACLE_HIT) {
			playSound(SoundEvents.MACE_SMASH_GROUND, 1.5F, 0.8F);
			if (target != null && target.isAlive() && isInReach(target)) {
				doHurtTarget(level, target);
			}
		}
	}

	/** La cible a pu s'écarter depuis le début du coup. */
	private boolean isInReach(LivingEntity target) {
		Vec3 way = target.position().subtract(position());
		boolean ahead = way.dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.0;
		return ahead && way.horizontalDistance() <= TENTACLE_REACH && Math.abs(way.y) <= TENTACLE_HEIGHT && hasLineOfSight(target);
	}

	/** Une tentacule arrêtée par un bouclier l'étourdit. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == HarmonizerAction.TENTACLE) {
			begin(HarmonizerAction.STUN);
			playSound(SoundEvents.SNIFFER_HURT, 2.0F, getVoicePitch());
		}
	}

	// ---- Liens de vie

	HarmonizerLinks links() {
		return links;
	}

	void link() {
		links.choose();
		begin(HarmonizerAction.LINK_START);
		playSound(SoundEvents.BREEZE_INHALE, 2.0F, 0.5F);
	}

	private void tickLinkStart() {
		if (actionTicks == BEAM_SHOT) {
			links.shoot();
			playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.2F);
		} else if (actionTicks == BEAM_ARRIVAL) {
			links.strengthen();
		}
	}

	void showBeam(int slot, Mob ally) {
		entityData.set(BEAM_TARGETS.get(slot), ally == null ? NOBODY : ally.getId());
	}

	// ---- Cri et invocation

	void summon() {
		entityData.set(SUMMONS, HarmonizerSummons.room(this));
		rifts = HarmonizerSummons.rifts(this, entityData.get(SUMMONS));
		shaken.clear();
		begin(HarmonizerAction.SUMMON);
		playSound(SoundEvents.BREEZE_INHALE, 2.0F, 0.6F);
	}

	private void tickSummon(ServerLevel level) {
		if (actionTicks == CRY_START) {
			playSound(SoundEvents.WARDEN_ROAR, 3.0F, 1.3F);
			playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
		}
		if (actionTicks >= CRY_START && actionTicks <= CRY_WAVE_END) {
			double radius = CRY_WAVE_START + (actionTicks - CRY_START) * CRY_WAVE_SPEED;
			for (LivingEntity victim : victims(level, radius)) {
				if (shaken.add(victim)) {
					strikeFrom(level, victim, CRY_DAMAGE, 0.8, 0.25);
				}
			}
		}
		for (int i = 0; i < rifts.size(); i++) {
			if (actionTicks == HarmonizerSummons.arrival(i)) {
				HarmonizerSummons.summon(level, this, rifts.get(i));
			}
		}
	}

	/** Les failles d'où sortent ses Sifters, dans le monde. */
	public List<Vec3> rifts() {
		return rifts;
	}

	// ---- Vortex

	void openVortex() {
		begin(HarmonizerAction.VORTEX);
		playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.6F);
	}

	private void tickVortex(ServerLevel level) {
		if (HarmonizerVortex.isPulling(actionTicks) && actionTicks % 14 == 0) {
			playSound(SoundEvents.BEACON_AMBIENT, 3.0F, 0.6F + actionTicks * 0.008F);
		}
		if (actionTicks == SLAM) {
			playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3.0F, 0.6F);
			playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 0.7F);
			for (LivingEntity victim : victims(level, SLAM_RADIUS)) {
				strikeFrom(level, victim, SLAM_DAMAGE, 1.4, 0.55);
			}
		}
	}

	/** Ceux que ses ondes peuvent blesser, à cette distance autour de lui : tout le monde sauf les créatures du Sift. */
	private List<LivingEntity> victims(ServerLevel level, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), victim ->
			victim != this && !(victim instanceof SiftCreature) && canAttack(victim)
				&& victim.position().subtract(position()).horizontalDistance() <= radius);
	}

	private void strikeFrom(ServerLevel level, LivingEntity victim, float damage, double push, double lift) {
		if (victim.hurtServer(level, damageSources().mobAttack(this), damage)) {
			Vec3 way = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
			victim.push(way.x * push, lift, way.z * push);
			victim.syncVelocity = true;
		}
	}

	// ---- Mort et rage

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!level().isClientSide() && dead) {
			links.release();
			begin(HarmonizerAction.DEATH);
		}
	}

	/** Il agonise, s'écroule, puis éclate : c'est à cet instant que la rage prend les Sifters autour de lui. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		actionTicks++;
		if (actionTicks == 40) {
			playSound(SoundEvents.WARDEN_ROAR, 3.0F, 1.6F);
		} else if (actionTicks == 63) {
			playSound(SoundEvents.MACE_SMASH_GROUND, 2.0F, 0.6F);
		} else if (actionTicks == BURST) {
			burst(level);
		} else if (actionTicks >= HarmonizerAction.DEATH.ticks()) {
			remove(RemovalReason.KILLED);
		}
	}

	private void burst(ServerLevel level) {
		playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.7F);
		playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 3.0F, 0.6F);
		for (Mob sifter : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(RAGE_RANGE), mob -> mob != this && mob.isAlive() && mob instanceof SiftCreature && distanceTo(mob) <= RAGE_RANGE)) {
			SiftersBoost.enrage(sifter);
			level.sendParticles(RAGE_DUST, sifter.getX(), sifter.getY(0.5), sifter.getZ(), 20, 0.4, 0.4, 0.4, 0.0);
		}
	}

	/** Mort ou déchargé, il ne laisse personne avec un lien sans fin, ni sa barre à l'écran. */
	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide()) {
			links.release();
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

	void turnTo(Entity target, float maxTurn) {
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
		return super.getVoicePitch() * 0.6F;
	}

	@Override
	protected float getSoundVolume() {
		return 2.0F;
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

	// ---- À chaque tick, et chez le joueur

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			if (!isRemoved()) {
				bossBar.tick(level);
			}
			return;
		}
		HarmonizerAction action = action();
		if (action != HarmonizerAction.NONE) {
			actionTicks++;
		}
		if (action == HarmonizerAction.SUMMON && rifts.isEmpty()) {
			rifts = HarmonizerSummons.rifts(this, entityData.get(SUMMONS));
		} else if (action == HarmonizerAction.VORTEX) {
			vortex.tick(actionTicks);
		}
		beamHeight = Mth.lerp(0.2F, beamHeight, action.isLinking() ? BEAM_HEIGHT_OPEN : BEAM_HEIGHT);
		for (int slot = 0; slot < beams.size(); slot++) {
			beams.get(slot).tick(level().getEntity(entityData.get(BEAM_TARGETS.get(slot))));
		}
	}

	/** Hauteur d'où partent ses faisceaux, en blocs. */
	public float beamHeight() {
		return beamHeight;
	}

	/** Les faisceaux visibles en ce moment, dans son repère. */
	public List<LifeBeam.Shape> beams(float partialTick) {
		return beams.stream().filter(LifeBeam::isVisible).map(beam -> beam.shape(this, beamHeight, partialTick)).toList();
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Harmonizer>("main", SMOOTH, Harmonizer::animate));
	}

	private static PlayState animate(AnimationTest<Harmonizer> test) {
		Harmonizer harmonizer = test.animatable();
		HarmonizerAction action = harmonizer.action();
		test.controller().setTransitionTicks(action == HarmonizerAction.NONE || action == HarmonizerAction.STUN ? SMOOTH : SNAPPY);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case TENTACLE -> TENTACLE;
			case LINK_START -> LINK_START;
			case LINK -> LINK;
			case LINK_BREAK -> LINK_BREAK;
			case SUMMON -> SUMMON;
			case VORTEX -> VORTEX;
			case STUN -> STUN;
			case DEATH -> DEATH;
			case NONE -> harmonizer.gait(test);
		});
	}

	/** Il nage plus ou moins vite selon la vitesse réelle. */
	private RawAnimation gait(AnimationTest<Harmonizer> test) {
		double pace = Math.hypot(getX() - xo, getZ() - zo);
		if (pace < FLY_THRESHOLD) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp((float) pace / FLY_PACE, 0.7F, 1.6F));
		return FLY;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
