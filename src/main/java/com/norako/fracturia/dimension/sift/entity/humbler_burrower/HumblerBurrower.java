package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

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
import com.norako.fracturia.dimension.sift.entity.humbler_mite.HumblerMite;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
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

import java.util.List;

/**
 * Humbler Burrower, le mini-boss des Fredonneurs. Il nage sous la terre, où seule sa nageoire dépasse, et n'en sort que pour
 * jaillir sous sa cible, ou quand on a cassé l'épine de son dos. À la surface, il lance du poison et des Mites.
 */
public final class HumblerBurrower extends Monster implements GeoEntity, Humbler {
	/** Il vit dans les grottes du Sift, et à la surface de ce biome. */
	public static final Identifier HOME = Fracturia.id("fungal_sporefields");
	/** Son modèle est agrandi d'autant pour mesurer 5 blocs et demi de long. */
	public static final float SCALE = 1.5F;

	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HumblerBurrower.class, EntityDataSerializers.INT);
	/** Vrai quand seule sa nageoire dépasse du sol. */
	private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(HumblerBurrower.class, EntityDataSerializers.BOOLEAN);

	/** S'il monte ou descend dans une paroi, sous terre. */
	private static final EntityDataAccessor<Integer> CLIMBING = SynchedEntityData.defineId(HumblerBurrower.class, EntityDataSerializers.INT);

	private static final EntityDimensions FIN = EntityDimensions.scalable(1.1F, 1.3F).withEyeHeight(0.9F);

	private static final double SIGHT_RANGE = 32.0;
	private static final double STROLL_SPEED = 0.7;
	/** Un joueur à moins de cette distance l'empêche de disparaître tout seul. */
	private static final double DESPAWN_DISTANCE = 96.0;
	/** Sans personne à chasser, il ressort de terre au bout de ce temps. */
	private static final int LONELY_TICKS = 60;

	private static final float MAX_SPINE = 30.0F;
	/** Temps pendant lequel un nouveau coup sur l'épine ne compte pas, comme pour toute créature. */
	private static final int SPINE_COOLDOWN = 10;
	private static final double TORN_OUT = 0.45;
	private static final float HELPLESS_DAMAGE = 1.5F;

	private static final float FIN_DAMAGE = 6.0F;
	private static final double FIN_REACH = 0.35;
	private static final double FIN_PUSH = 0.7;
	private static final int FIN_COOLDOWN = 15;

	/**
	 * Moments forts de ses actions, en ticks. L'animation a deux ticks de retard chez le joueur :
	 * ils sont décalés d'autant.
	 */
	private static final int SPAWN_FIN_DOWN = 28;
	private static final int SPAWN_OUT = 38;
	private static final int SPAWN_ROAR = 66;
	private static final int EMERGE_OUT = 15;
	/** Entre sa sortie de terre et le moment où il retombe. */
	private static final int LEAP = 14;
	private static final int DIG_PLUNGE = 10;
	private static final int DIG_BURIED = 28;
	private static final int DIG_FIN_UP = 34;
	/** Il avance en plongeant : c'est l'animation qui donne ces deux instants et cette distance. */
	private static final int DIG_SLIDE_START = 14;
	private static final int DIG_SLIDE_END = 31;
	private static final double DIG_SLIDE = 1.875 / (DIG_SLIDE_END - DIG_SLIDE_START);
	private static final int DUG_UP_LANDING = 15;
	private static final int POISON_STOMP = 9;
	private static final int POISON_LAUNCH = 17;
	private static final int DEATH_FALL = 27;
	private static final int DEATH_SINK = 44;

	private static final float ERUPTION_DAMAGE = 10.0F;
	private static final double ERUPTION_RADIUS = 2.2;
	private static final double ERUPTION_HEIGHT = 3.0;
	/** Un joueur retombe à 5 blocs environ : une fois par terre, il voit la bête en entier. */
	private static final double ERUPTION_PUSH = 0.95;
	private static final double MOB_PUSH = 0.42;

	/** Les trois mottes : l'une sur la cible, les autres de chaque côté. Chacune a sa durée de vol. */
	private static final int[] CLOD_FLIGHTS = {17, 20, 18};
	private static final double CLOD_SPREAD = 2.0;
	private static final double CLOD_START = 1.7;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation BURIED_SWIM = RawAnimation.begin().thenLoop("buried");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation SPAWN = RawAnimation.begin().thenPlayAndHold("spawn");
	private static final RawAnimation DIG = RawAnimation.begin().thenPlayAndHold("dig");
	private static final RawAnimation EMERGE = RawAnimation.begin().thenPlayAndHold("emerge");
	private static final RawAnimation POISON = RawAnimation.begin().thenPlayAndHold("poison");
	private static final RawAnimation SUMMON = RawAnimation.begin().thenPlayAndHold("summon");
	private static final RawAnimation DUG_UP = RawAnimation.begin().thenPlayAndHold("dug_up");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 5;
	private static final int SNAPPY = 2;
	/** Vitesse réelle, en blocs par tick, à laquelle ses pelles collent au sol. */
	private static final float WALK_PACE = 0.15F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final HumblerBurrowerBossBar bossBar = new HumblerBurrowerBossBar(this);
	private final BurrowerClimb climb = new BurrowerClimb(this);
	private final BurrowerTilt tilt = new BurrowerTilt();
	private final BurrowerDirt dirt;
	private int actionTicks;
	private float spine = MAX_SPINE;
	private int spineSafeUntil;
	private int nextFinHit;
	private int lonelyTicks;
	private boolean sneaking;

	public HumblerBurrower(EntityType<? extends HumblerBurrower> type, Level level) {
		super(type, level);
		dirt = new BurrowerDirt(level);
		xpReward = 40;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 120.0)
			.add(Attributes.MOVEMENT_SPEED, 0.22)
			.add(Attributes.ATTACK_DAMAGE, ERUPTION_DAMAGE)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.1)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new HumblerBurrowerFightGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HumblerBurrowerAction.NONE.ordinal());
		entityData.define(BURIED, false);
		entityData.define(CLIMBING, BurrowerClimb.Way.NONE.ordinal());
	}

	/** Il arrive toujours en sortant de terre. */
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
		entityData.set(BURIED, true);
		begin(HumblerBurrowerAction.SPAWN);
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	@Override
	public int souls() {
		return 10;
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

	// ---- Actions

	public HumblerBurrowerAction action() {
		return HumblerBurrowerAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de l'action en cours. */
	public int actionTicks() {
		return actionTicks;
	}

	void begin(HumblerBurrowerAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (BURIED.equals(data)) {
			refreshDimensions();
		} else if (ACTION.equals(data) && level().isClientSide()) {
			actionTicks = 0;
		}
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			tickAction(level);
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		HumblerBurrowerAction action = action();
		if (action == HumblerBurrowerAction.NONE) {
			return;
		}
		actionTicks++;
		switch (action) {
			case SPAWN -> tickSpawn(level);
			case DIG -> tickDig();
			case BURIED -> tickBuried(level);
			case EMERGE -> tickEmerge(level);
			case POISON -> tickPoison(level);
			case SUMMON -> tickSummon(level);
			case DUG_UP -> tickDugUp();
			default -> {
			}
		}
		if (action == action() && actionTicks >= action.ticks()) {
			begin(action.next());
		}
	}

	/** Pendant ses actions, il ne décide plus de ses mouvements ni de son regard. Sous terre, il nage librement. */
	@Override
	protected boolean isImmobile() {
		HumblerBurrowerAction action = action();
		return super.isImmobile() || action != HumblerBurrowerAction.NONE && action != HumblerBurrowerAction.BURIED;
	}

	private void tickSpawn(ServerLevel level) {
		if (actionTicks % 8 == 2 && actionTicks < SPAWN_OUT) {
			rumble(0.8F);
		}
		if (actionTicks == SPAWN_OUT) {
			erupt(level);
		} else if (actionTicks == SPAWN_OUT + LEAP) {
			land();
		} else if (actionTicks == SPAWN_ROAR) {
			playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.2F);
			playSound(SoundEvents.SNIFFER_HURT, 3.0F, 0.5F);
		}
	}

	// ---- Sous terre

	/** Vrai quand seule sa nageoire dépasse du sol. */
	public boolean isBuried() {
		return entityData.get(BURIED);
	}

	/** Sous terre, on ne peut toucher que sa nageoire. */
	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return isBuried() ? FIN : super.getDefaultDimensions(pose);
	}

	/** S'il est dans une paroi, et dans quel sens il la longe. */
	public BurrowerClimb.Way climbing() {
		return BurrowerClimb.Way.values()[entityData.get(CLIMBING)];
	}

	public boolean isClimbing() {
		return climbing() != BurrowerClimb.Way.NONE;
	}

	void climb(BurrowerClimb.Way way) {
		entityData.set(CLIMBING, way.ordinal());
	}

	private void tickDig() {
		if (actionTicks == DIG_PLUNGE) {
			land();
		} else if (actionTicks > DIG_PLUNGE && actionTicks < DIG_BURIED && actionTicks % 4 == 0) {
			rumble(1.2F);
		} else if (actionTicks == DIG_BURIED) {
			entityData.set(BURIED, true);
			spine = MAX_SPINE;
		}
		if (actionTicks >= DIG_SLIDE_START && actionTicks < DIG_SLIDE_END) {
			Vec3 slide = Vec3.directionFromRotation(0.0F, yBodyRot).scale(DIG_SLIDE);
			setDeltaMovement(slide.x, getDeltaMovement().y, slide.z);
		}
	}

	/** Il se glisse sous sa cible : sa nageoire ne la blesse pas, sinon elle la repousserait juste avant qu'il jaillisse. */
	void sneak(boolean sneaking) {
		this.sneaking = sneaking;
	}

	private void tickBuried(ServerLevel level) {
		if (actionTicks % 7 == 0) {
			rumble(0.5F);
		}
		if (isClimbing()) {
			face(climb.forward().toYRot());
			climb.tick();
		}
		if (!sneaking) {
			cutWithFin(level);
		}
		lonelyTicks = getTarget() == null ? lonelyTicks + 1 : 0;
		if (lonelyTicks > LONELY_TICKS && !isClimbing()) {
			begin(HumblerBurrowerAction.EMERGE);
		}
	}

	/**
	 * Il avance droit devant lui, en tournant d'au plus maxTurn degrés vers cette direction, et s'engage dans les parois.
	 *
	 * @param far s'il est prêt à franchir une grande paroi
	 * @return faux si le chemin est barré par une paroi trop grande, ou par le vide
	 */
	boolean swim(Vec3 way, double speed, float maxTurn, boolean far) {
		turnToward(way.x, way.z, maxTurn);
		Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
		BurrowerClimb.Path path = climb.look(ahead, speed, far);
		if (path != BurrowerClimb.Path.CLIMBING) {
			double advance = path == BurrowerClimb.Path.BLOCKED ? 0.0 : speed;
			setDeltaMovement(ahead.x * advance, getDeltaMovement().y, ahead.z * advance);
		}
		return path != BurrowerClimb.Path.BLOCKED;
	}

	/** Sa nageoire tranche tout ce qu'elle traverse, sauf les créatures du Sift. */
	private void cutWithFin(ServerLevel level) {
		if (tickCount < nextFinHit) {
			return;
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FIN_REACH), this::canHarm)) {
			nextFinHit = tickCount + FIN_COOLDOWN;
			if (victim.hurtServer(level, damageSources().mobAttack(this), FIN_DAMAGE)) {
				// Vers l'avant et vers le côté où se trouve la victime
				Vec3 away = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().add(ahead).normalize();
				victim.push(away.x * FIN_PUSH, 0.3, away.z * FIN_PUSH);
				victim.syncVelocity = true;
				playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
			}
		}
	}

	private boolean canHarm(LivingEntity victim) {
		return victim != this && !(victim instanceof SiftCreature) && canAttack(victim) && !victim.isSpectator();
	}

	// ---- Jaillissement

	private void tickEmerge(ServerLevel level) {
		if (actionTicks == 1 || actionTicks == 7) {
			rumble(2.0F);
			playSound(SoundEvents.WARDEN_DIG, 1.5F, 1.4F);
		}
		if (actionTicks == EMERGE_OUT) {
			erupt(level);
		} else if (actionTicks == EMERGE_OUT + LEAP) {
			land();
		}
	}

	/** Il sort de terre d'un coup : ce qui se trouve au-dessus s'envole, et un joueur retombe par terre, étourdi. */
	private void erupt(ServerLevel level) {
		entityData.set(BURIED, false);
		playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.5F, 0.6F);
		playSound(SoundEvents.RAVAGER_ROAR, 2.5F, 1.4F);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(ERUPTION_RADIUS, 1.0, ERUPTION_RADIUS), this::isAbove)) {
			if (!victim.hurtServer(level, damageSources().mobAttack(this), ERUPTION_DAMAGE)) {
				continue;
			}
			Vec3 way = Vec3.directionFromRotation(0.0F, yBodyRot);
			if (victim instanceof ServerPlayer player) {
				Knockdown.knock(player, way, ERUPTION_PUSH);
			} else {
				victim.push(way.x * MOB_PUSH, 0.75, way.z * MOB_PUSH);
				victim.syncVelocity = true;
			}
		}
	}

	private boolean isAbove(LivingEntity victim) {
		Vec3 way = victim.position().subtract(position());
		return canHarm(victim) && way.horizontalDistance() <= ERUPTION_RADIUS && Math.abs(way.y) <= ERUPTION_HEIGHT;
	}

	private void land() {
		playSound(SoundEvents.MACE_SMASH_GROUND, 1.8F, 0.6F);
		playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
	}

	private void rumble(float volume) {
		playSound(getBlockStateOn().getSoundType().getBreakSound(), volume, 0.5F + 0.2F * random.nextFloat());
	}

	// ---- Poison et Mites

	private void tickPoison(ServerLevel level) {
		LivingEntity target = getTarget();
		if (target != null && actionTicks < POISON_LAUNCH - 3) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == POISON_STOMP) {
			land();
		} else if (actionTicks == POISON_LAUNCH) {
			playSound(SoundEvents.SNIFFER_DROP_SEED, 2.0F, 0.6F);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F);
			throwClods(level, target);
		}
	}

	private void throwClods(ServerLevel level, LivingEntity target) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
		Vec3 side = Vec3.directionFromRotation(0.0F, yBodyRot + 90.0F);
		Vec3 aim = target != null ? target.position().add(0.0, 0.2, 0.0) : position().add(ahead.scale(8.0));
		for (int i = 0; i < CLOD_FLIGHTS.length; i++) {
			int lane = i - 1;
			Vec3 from = position().add(ahead.scale(CLOD_START)).add(side.scale(lane * 0.8)).add(0.0, 1.4, 0.0);
			PoisonClod.launch(level, this, from, aim.add(side.scale(lane * CLOD_SPREAD)), CLOD_FLIGHTS[i]);
		}
	}

	private void tickSummon(ServerLevel level) {
		if (actionTicks == 1) {
			playSound(SoundEvents.SNIFFER_SCENTING, 2.0F, 0.5F);
		}
		BurrowerMites.tick(level, this, actionTicks);
	}

	// ---- Épine et dégâts

	/** Ce qui reste de son épine, de 0, cassée, à 1. */
	float spine() {
		return Math.max(0.0F, spine / MAX_SPINE);
	}

	/** Sous terre, les coups portent sur l'épine. Arraché du sol, il encaisse plus. Les Mites qui explosent ne lui font rien. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof HumblerMite) {
			return false;
		}
		if (isBuried() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return hurtSpine(level, source, damage);
		}
		HumblerBurrowerAction action = action();
		boolean helpless = action == HumblerBurrowerAction.DUG_UP || action == HumblerBurrowerAction.STUN;
		return super.hurtServer(level, source, helpless ? damage * HELPLESS_DAMAGE : damage);
	}

	private boolean hurtSpine(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() == null || isInvulnerableTo(level, source) || isDeadOrDying() || damage <= 0.0F || tickCount < spineSafeUntil) {
			return false;
		}
		spineSafeUntil = tickCount + SPINE_COOLDOWN;
		spine -= damage;
		resolveMobResponsibleForDamage(source);
		resolvePlayerResponsibleForDamage(source);
		level.broadcastDamageEvent(this, source);
		playSound(SoundEvents.TURTLE_EGG_CRACK, 1.5F, 0.6F + 0.4F * spine());
		if (spine <= 0.0F) {
			breakSpine();
		}
		return true;
	}

	private void breakSpine() {
		spine = 0.0F;
		getNavigation().stop();
		// Dans une paroi, il est arraché vers l'extérieur
		Vec3 out = climb.forward().getUnitVec3().scale(climbing() == BurrowerClimb.Way.UP ? -TORN_OUT : TORN_OUT);
		setDeltaMovement(isClimbing() ? out : Vec3.ZERO);
		climb.stop();
		entityData.set(BURIED, false);
		begin(HumblerBurrowerAction.DUG_UP);
		playSound(SoundEvents.ITEM_BREAK.value(), 2.5F, 0.6F);
		playSound(SoundEvents.TURTLE_EGG_BREAK, 2.5F, 0.6F);
		playSound(SoundEvents.RAVAGER_HURT, 2.5F, 1.3F);
	}

	private void tickDugUp() {
		if (actionTicks == DUG_UP_LANDING) {
			land();
			playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 1.3F);
		}
	}

	/** Il est chez lui dans la terre. */
	@Override
	public boolean isInWall() {
		return false;
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void pushEntities() {
		if (!isBuried()) {
			super.pushEntities();
		}
	}

	// ---- Mort

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!level().isClientSide() && dead) {
			climb.stop();
			entityData.set(BURIED, false);
			begin(HumblerBurrowerAction.DEATH);
		}
	}

	/** Il se cabre, bascule, et la terre le reprend. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (level().isClientSide()) {
			return;
		}
		actionTicks++;
		if (actionTicks == DEATH_FALL) {
			land();
		} else if (actionTicks >= DEATH_SINK && actionTicks % 8 == 0) {
			rumble(1.2F);
		}
		if (actionTicks >= HumblerBurrowerAction.DEATH.ticks()) {
			remove(RemovalReason.KILLED);
		}
	}

	/** Mort ou déchargé, il ne laisse pas sa barre à l'écran. */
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
		if (action() != HumblerBurrowerAction.NONE) {
			actionTicks++;
		}
		if (isClimbing()) {
			setYBodyRot(getYRot());
		}
		tilt.tick(this, dirt);
		dirt.tick();
		moveDirt();
	}

	/** Les mottes de terre qu'il remue, et où elles sont. */
	public List<BurrowerDirt.Clod> clods() {
		return dirt.clods();
	}

	/** Son inclinaison, en degrés : 90 quand il monte dans une paroi, -90 quand il y descend. */
	public float tilt(float partialTick) {
		return tilt.angle(partialTick);
	}

	/** De quel côté se trouve la terre où il nage. */
	private Direction ground() {
		Direction ahead = Direction.fromYRot(yBodyRot);
		return switch (climbing()) {
			case NONE -> Direction.DOWN;
			case UP -> ahead;
			case DOWN -> ahead.getOpposite();
		};
	}

	private void moveDirt() {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
		switch (action()) {
			case SPAWN -> {
				if (actionTicks < SPAWN_FIN_DOWN) {
					boil(1, 0.5);
				} else if (actionTicks < SPAWN_OUT) {
					boil(3, 1.0);
				}
				splash(actionTicks - SPAWN_OUT, ahead);
			}
			case BURIED -> {
				boolean climbing = isClimbing();
				Vec3 fin = climbing ? getBoundingBox().getCenter() : position().add(ahead.scale(0.2));
				dirt.furrow(fin, yBodyRot, ground());
				if (climbing) {
					// Une paroi se creuse plus violemment que le sol
					dirt.burst(fin, 4, 0.5, 0.1, 0.24, 0.22F, ground());
				} else if (tickCount % 3 == 0) {
					dirt.burst(position().add(ahead.scale(0.7)), 2, 0.2, 0.06, 0.2, 0.16F);
				}
			}
			case EMERGE -> {
				if (actionTicks < EMERGE_OUT) {
					boil(4, 1.2);
				}
				splash(actionTicks - EMERGE_OUT, ahead);
			}
			case DIG -> {
				if (actionTicks == DIG_PLUNGE) {
					dirt.mound(position().add(ahead.scale(1.4)), 1.3, 22, 40);
				}
				if (actionTicks >= DIG_PLUNGE && actionTicks < DIG_BURIED) {
					dirt.burst(position().add(ahead.scale(1.2)), 7, 0.8, 0.16, 0.42, 0.26F);
				} else if (actionTicks >= DIG_FIN_UP) {
					dirt.furrow(position(), yBodyRot, Direction.DOWN);
				}
			}
			case DUG_UP -> {
				if (actionTicks == 1) {
					dirt.mound(position(), 1.6, 28, 90);
					dirt.burst(position(), 60, 1.2, 0.24, 0.6, 0.34F);
				} else if (actionTicks == DUG_UP_LANDING) {
					dirt.burst(position(), 24, 1.6, 0.18, 0.25, 0.24F);
					dust(30, 1.8);
				}
			}
			case POISON -> {
				if (actionTicks == POISON_STOMP || actionTicks == POISON_LAUNCH) {
					dirt.burst(position().add(ahead.scale(1.7)), 22, 1.2, 0.14, 0.35, 0.24F);
				}
			}
			case DEATH -> {
				if (actionTicks == DEATH_FALL) {
					dirt.burst(position(), 30, 1.8, 0.18, 0.28, 0.26F);
					dust(30, 1.8);
				} else if (actionTicks == DEATH_SINK) {
					dirt.mound(position(), 1.9, 34, 45);
				} else if (actionTicks > DEATH_SINK) {
					boil(3, 1.8);
				}
			}
			default -> {
			}
		}
	}

	/** La terre se soulève avant qu'il ne sorte. */
	private void boil(int count, double radius) {
		dirt.burst(position(), count, radius, 0.05, 0.22, 0.24F);
		if (actionTicks % 3 == 0) {
			dirt.mound(position(), radius * 0.8, 4, 14);
		}
	}

	/** Il jaillit, puis retombe un peu plus tard. */
	private void splash(int sinceOut, Vec3 ahead) {
		if (sinceOut == 0) {
			dirt.mound(position(), 1.7, 30, 60);
			dirt.burst(position(), 80, 1.3, 0.28, 0.75, 0.36F);
			dust(40, 1.4);
		} else if (sinceOut == LEAP) {
			dirt.burst(position().add(ahead), 30, 1.6, 0.2, 0.26, 0.26F);
			dust(40, 2.0);
		}
	}

	private void dust(int count, double radius) {
		BlockState ground = getBlockStateOn();
		if (ground.isAir()) {
			return;
		}
		BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, ground);
		for (int i = 0; i < count; i++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double away = radius * (0.5 + 0.5 * random.nextDouble());
			level().addParticle(particle, getX() + Mth.cos(angle) * away, getY() + 0.1, getZ() + Mth.sin(angle) * away, Mth.cos(angle) * 0.25, 0.15, Mth.sin(angle) * 0.25);
		}
	}

	// ---- Allure et sons

	public void turnTo(Entity target, float maxTurn) {
		turnToward(target.getX() - getX(), target.getZ() - getZ(), maxTurn);
	}

	private void turnToward(double x, double z, float maxTurn) {
		face(Mth.approachDegrees(yBodyRot, (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F, maxTurn));
	}

	private void face(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	/** Sa tête tourne à peine : c'est tout le corps qui suit son regard. */
	@Override
	public int getMaxHeadYRot() {
		return 10;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.7F;
	}

	@Override
	protected float getSoundVolume() {
		return 1.6F;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isBuried() ? null : SoundEvents.SNIFFER_IDLE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.RAVAGER_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		if (!isBuried()) {
			playSound(SoundEvents.ROOTED_DIRT_STEP, 0.6F, 0.6F);
		}
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<HumblerBurrower>("main", SMOOTH, HumblerBurrower::animate));
	}

	private static PlayState animate(AnimationTest<HumblerBurrower> test) {
		HumblerBurrower burrower = test.animatable();
		HumblerBurrowerAction action = burrower.action();
		test.controller().setTransitionTicks(switch (action) {
			case SPAWN -> 0;
			case NONE, DIG, STUN -> SMOOTH;
			default -> SNAPPY;
		});
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case SPAWN -> SPAWN;
			case DIG -> DIG;
			case BURIED -> BURIED_SWIM;
			case EMERGE -> EMERGE;
			case POISON -> POISON;
			case SUMMON -> SUMMON;
			case DUG_UP -> DUG_UP;
			case STUN -> STUN;
			case DEATH -> DEATH;
			case NONE -> burrower.gait(test);
		});
	}

	/** Il rampe plus ou moins vite selon la vitesse réelle. */
	private RawAnimation gait(AnimationTest<HumblerBurrower> test) {
		if (!test.isMoving()) {
			return IDLE;
		}
		test.setControllerSpeed(Mth.clamp((float) Math.hypot(getX() - xo, getZ() - zo) / WALK_PACE, 0.6F, 1.8F));
		return WALK;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
