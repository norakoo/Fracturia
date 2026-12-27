package com.norako.fracturia.dimension.sift.entity.hunter;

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
import com.norako.fracturia.dimension.sift.entity.SculkersSpawning;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Hunter : il court sur sa cible. De loin, il l'attrape avec une chaîne magique et la tire à lui ; à portée, il bondit griffes
 * en avant ; collé à elle, il envoie une onde d'âmes. Un bond manqué l'étourdit.
 */
public final class Hunter extends Monster implements GeoEntity, Sculker {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Hunter.class, EntityDataSerializers.INT);
	/** Où va le bout de sa chaîne, en blocs depuis ses pieds. */
	private static final EntityDataAccessor<Vector3fc> CHAIN_END = SynchedEntityData.defineId(Hunter.class, EntityDataSerializers.VECTOR3);
	/** Numéro de la créature prise dans sa chaîne, ou NOBODY. */
	private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(Hunter.class, EntityDataSerializers.INT);
	private static final int NOBODY = -1;

	private static final double STROLL_SPEED = 0.65;
	private static final float SIGHT_RANGE = 24.0F;

	/** Chain and Pull, en ticks : il vise, puis lance, puis tire. L'animation a deux ticks de retard chez le joueur. */
	private static final int AIM = 14;
	public static final int THROW = 16;
	private static final int PULL = 24;
	/** Vitesse de la chaîne, en blocs par tick, et sa longueur. */
	public static final float CHAIN_SPEED = 2.0F;
	private static final double CHAIN_LENGTH = 15.0;
	/** La chaîne touche ce qui passe à cette distance d'elle. */
	private static final double CHAIN_WIDTH = 0.3;
	private static final double CHAIN_HEIGHT = 1.2;
	/** Il amène sa proie jusqu'ici, devant lui. */
	private static final double PREY_DISTANCE = 2.6;
	private static final double MAX_PULL_SPEED = 1.8;
	private static final double PULL_EASE = 0.33;

	/** Son bond, en ticks : il décolle, il retombe et frappe. */
	private static final int LEAP = 7;
	public static final int STRIKE = 17;
	private static final double LEAP_HEIGHT = 1.9;
	/** Il vise juste devant sa cible, et ne saute pas plus loin que ça. */
	private static final double LEAP_STOP = 1.3;
	private static final double MAX_LEAP = 4.5;
	private static final int MISSED = 21;

	private static final float CLAW_DAMAGE = 14.0F;
	/** Ce qui passe à travers un bouclier. */
	private static final float PIERCING_DAMAGE = 5.0F;
	private static final ResourceKey<DamageType> PIERCING = ResourceKey.create(Registries.DAMAGE_TYPE, Fracturia.id("piercing_claws"));
	private static final double CLAW_REACH = 2.4;
	private static final double CLAW_HEIGHT = 1.0;
	/** Ses griffes touchent ce qui est devant lui : 0,2 donne presque 80 degrés de chaque côté. */
	private static final double CLAW_ARC = 0.2;
	private static final double CLAW_KNOCKBACK = 0.7;

	/** Soul Wave, en ticks : il décolle, il retombe. */
	private static final int JUMP = 6;
	private static final int SLAM = 16;
	/** L'onde part un peu après, quand le joueur le voit toucher le sol. */
	private static final int RELEASE = 18;
	private static final double JUMP_HEIGHT = 1.3;

	/** Il ne saute pas dans un trou plus profond que ça. */
	private static final int MAX_FALL = 3;

	private static final DustParticleOptions CYAN_SPARK = new DustParticleOptions(0x39D2E4, 1.1F);
	private static final DustParticleOptions ORANGE_SPARK = new DustParticleOptions(0xFF8350, 1.1F);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_AGGRESSIVE = RawAnimation.begin().thenLoop("idle_aggressive");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN_AGGRESSIVE = RawAnimation.begin().thenLoop("run_aggressive");
	private static final RawAnimation ATTACK = RawAnimation.begin().thenPlayAndHold("attack");
	private static final RawAnimation LASSO_ATTACK = RawAnimation.begin().thenPlayAndHold("lasso_attack");
	private static final RawAnimation SOUL_STOMP = RawAnimation.begin().thenPlayAndHold("soul_stomp");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	/** Fondu entre deux animations, en ticks. */
	private static final int SMOOTH = 4;
	private static final int SNAPPY = 2;
	/** Vitesses réelles, en blocs par tick, auxquelles les pieds collent au sol. */
	private static final float WALK_PACE = 0.109F;
	private static final float RUN_PACE = 0.4F;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int actionTicks;
	private int lastPounce = -1000;
	/** Sens et longueur de son bond, choisis au décollage. */
	private Vec3 leap = Vec3.ZERO;
	private boolean struck;

	public Hunter(EntityType<? extends Hunter> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 34.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.ATTACK_DAMAGE, CLAW_DAMAGE)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, SIGHT_RANGE);
	}

	public static boolean checkSpawnRules(EntityType<Hunter> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || SculkersSpawning.isAtHome(Hunter.class, level, pos, random));
	}

	/** Les monstres fuient la lumière, or le Sift est toujours éclairé : lui s'y plaît partout. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0.0F;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new HunterAttackGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, SiftCreature.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HunterAction.NONE.ordinal());
		entityData.define(CHAIN_END, new Vector3f());
		entityData.define(PREY, NOBODY);
	}

	@Override
	public int souls() {
		return 6;
	}

	// ---- Actions

	public HunterAction action() {
		return HunterAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de son action, en ticks. */
	public float actionTime(float partialTick) {
		return actionTicks + partialTick;
	}

	private void begin(HunterAction action) {
		actionTicks = 0;
		entityData.set(ACTION, action.ordinal());
	}

	void pounce(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(HunterAction.POUNCE);
		lastPounce = tickCount;
		leap = Vec3.ZERO;
		struck = false;
		playSound(SoundEvents.HOGLIN_ANGRY, 1.0F, 1.5F);
	}

	void throwChain(LivingEntity target) {
		turnTo(target, 180.0F);
		letGo();
		begin(HunterAction.LASSO);
	}

	void stomp(LivingEntity target) {
		turnTo(target, 180.0F);
		begin(HunterAction.SOUL_STOMP);
	}

	/** Moment de son dernier bond, sur sa propre horloge. */
	int lastPounce() {
		return lastPounce;
	}

	/** Où va le bout de sa chaîne, en blocs depuis ses pieds. */
	public Vector3fc chainEnd() {
		return entityData.get(CHAIN_END);
	}

	/** Celui qui est pris dans sa chaîne, s'il y en a un. */
	public @Nullable LivingEntity prey() {
		int id = entityData.get(PREY);
		return id != NOBODY && level().getEntity(id) instanceof LivingEntity prey ? prey : null;
	}

	private void letGo() {
		LivingEntity prey = prey();
		if (prey != null) {
			SoulBinding.release(prey);
		}
		entityData.set(PREY, NOBODY);
	}

	/** Mort ou parti, il ne garde personne prisonnier. */
	@Override
	public void onRemoval(RemovalReason reason) {
		if (!level().isClientSide()) {
			letGo();
		}
		super.onRemoval(reason);
	}

	@Override
	public void die(DamageSource source) {
		if (!level().isClientSide()) {
			letGo();
		}
		super.die(source);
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
		if (action() != HunterAction.NONE && isAlive()) {
			actionTicks++;
			if (level() instanceof ServerLevel level) {
				tickAction(level);
			}
		}
		super.aiStep();
	}

	private void tickAction(ServerLevel level) {
		HunterAction action = action();
		switch (action) {
			case POUNCE -> tickPounce(level);
			case LASSO -> tickLasso(level);
			case SOUL_STOMP -> tickStomp(level);
			default -> {
			}
		}
		if (action() == action && actionTicks >= action.ticks()) {
			letGo();
			begin(HunterAction.NONE);
		}
	}

	// ---- Chain and Pull

	private void tickLasso(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < AIM && target != null) {
			turnTo(target, 15.0F);
			if (actionTicks % 6 == 3) {
				playSound(SoundEvents.CHAIN_STEP, 1.0F, 1.2F);
			}
		} else if (actionTicks == AIM) {
			aim(level, target);
		}
		if (actionTicks == THROW) {
			playSound(SoundEvents.CHAIN_FALL, 1.4F, 1.3F);
			playSound(SoundEvents.FISHING_BOBBER_THROW, 1.2F, 0.6F);
		}
		LivingEntity prey = prey();
		if (prey == null) {
			if (actionTicks > THROW) {
				reach(level, actionTicks - THROW);
			}
		} else if (!prey.isAlive()) {
			letGo();
		} else {
			if (actionTicks == PULL) {
				playSound(SoundEvents.TRIDENT_RETURN, 1.4F, 0.7F);
			}
			pull(prey);
			if (actionTicks == HunterAction.LASSO.ticks() - 1) {
				pounce(prey);
			}
		}
	}

	/** Après ça, la chaîne part tout droit : sa cible peut encore s'écarter. */
	private void aim(ServerLevel level, @Nullable LivingEntity target) {
		Vec3 hand = position().add(0.0, CHAIN_HEIGHT, 0.0);
		Vec3 way = target == null ? Vec3.directionFromRotation(0.0F, yBodyRot) : hand.vectorTo(target.position().add(0.0, target.getBbHeight() * 0.55, 0.0)).normalize();
		Vec3 end = level.clip(new ClipContext(hand, hand.add(way.scale(CHAIN_LENGTH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		entityData.set(CHAIN_END, position().vectorTo(end).toVector3f());
	}

	/** Le bout de la chaîne avance ; il prend le premier joueur, ou sa cible, sur son chemin. */
	private void reach(ServerLevel level, int ticks) {
		Vec3 hand = position().add(0.0, CHAIN_HEIGHT, 0.0);
		Vec3 end = position().add(new Vec3(chainEnd()));
		double length = hand.distanceTo(end);
		double from = (ticks - 1) * CHAIN_SPEED;
		if (from >= length) {
			return;
		}
		Vec3 way = hand.vectorTo(end).normalize();
		Vec3 start = hand.add(way.scale(from));
		Vec3 stop = hand.add(way.scale(Math.min(length, from + CHAIN_SPEED)));
		LivingEntity caught = null;
		double nearest = Double.MAX_VALUE;
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, stop).inflate(1.0), this::canCatch)) {
			AABB box = entity.getBoundingBox().inflate(CHAIN_WIDTH);
			double distance = distanceToSqr(entity);
			if (distance < nearest && (box.contains(start) || box.clip(start, stop).isPresent())) {
				caught = entity;
				nearest = distance;
			}
		}
		if (caught != null) {
			SoulBinding.bind(caught);
			entityData.set(PREY, caught.getId());
			caught.playSound(SoundEvents.CHAIN_PLACE, 1.5F, 0.8F);
			level.sendParticles(CYAN_SPARK, caught.getX(), caught.getY(0.5), caught.getZ(), 14, 0.35, 0.5, 0.35, 0.0);
		}
	}

	private boolean canCatch(LivingEntity entity) {
		return entity != this && entity.isAlive() && !(entity instanceof SiftCreature)
			&& (entity == getTarget() || entity instanceof Player player && !player.isCreative() && !player.isSpectator());
	}

	private void pull(LivingEntity prey) {
		turnTo(prey, 20.0F);
		Vec3 way = position().vectorTo(prey.position());
		double left = way.horizontalDistance() - PREY_DISTANCE;
		if (actionTicks < PULL || left < 0.05) {
			SoulBinding.drag(prey, new Vec3(0.0, Math.min(0.0, prey.getDeltaMovement().y), 0.0));
			return;
		}
		// Elle ralentit en arrivant : un joueur obéit avec un peu de retard, il finirait sinon derrière lui
		double speed = Math.min(MAX_PULL_SPEED, left * PULL_EASE);
		Vec3 back = way.multiply(1.0, 0.0, 1.0).normalize().scale(-speed);
		// Il la soulève un peu, pour qu'aucune marche ne l'arrête
		SoulBinding.drag(prey, new Vec3(back.x, Mth.clamp(-way.y * 0.3, -0.4, 0.5) + 0.12, back.z));
	}

	// ---- Le bond

	private void tickPounce(ServerLevel level) {
		LivingEntity prey = prey();
		if (prey != null) {
			SoulBinding.drag(prey, new Vec3(0.0, Math.min(0.0, prey.getDeltaMovement().y), 0.0));
		}
		if (actionTicks < LEAP) {
			LivingEntity target = prey == null ? getTarget() : prey;
			if (target != null) {
				turnTo(target, 20.0F);
			}
			return;
		}
		if (actionTicks == LEAP) {
			leap = leapTo(level, prey == null ? getTarget() : prey);
			playSound(SoundEvents.BREEZE_JUMP, 1.0F, 0.8F);
		}
		if (actionTicks < STRIKE) {
			float before = (actionTicks - LEAP) / (float) (STRIKE - LEAP);
			float after = (actionTicks + 1 - LEAP) / (float) (STRIKE - LEAP);
			double up = LEAP_HEIGHT * (arch(after) - arch(before));
			setDeltaMovement(leap.x * (after - before), up, leap.z * (after - before));
			resetFallDistance();
		} else if (actionTicks == STRIKE) {
			setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
			strike(level);
			letGo();
		} else if (actionTicks == MISSED && !struck) {
			begin(HunterAction.STUN);
			playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 1.2F, 0.8F);
		}
	}

	/** Une courbe de saut, de 0 au sol à 1 au plus haut. */
	private static double arch(float progress) {
		double way = Math.pow(progress, 0.85);
		return 4.0 * way * (1.0 - way);
	}

	/** Il vise juste devant sa cible, et raccourcit son bond plutôt que de tomber dans le vide. */
	private Vec3 leapTo(ServerLevel level, @Nullable LivingEntity target) {
		if (target == null) {
			return Vec3.ZERO;
		}
		Vec3 way = position().vectorTo(target.position()).multiply(1.0, 0.0, 1.0);
		double length = Mth.clamp(way.length() - LEAP_STOP, 0.0, MAX_LEAP);
		Vec3 ahead = way.normalize();
		while (length > 0.0 && !hasGround(level, position().add(ahead.scale(length)))) {
			length = Math.max(0.0, length - 0.5);
		}
		return ahead.scale(length);
	}

	private boolean hasGround(ServerLevel level, Vec3 at) {
		AABB below = getBoundingBox().move(position().vectorTo(at)).expandTowards(0.0, -MAX_FALL, 0.0);
		return !level.noCollision(this, below);
	}

	/** Lacère tout ce qui est devant lui, sauf les créatures du Sift. */
	private void strike(ServerLevel level) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F);
		AABB around = getBoundingBox().inflate(CLAW_REACH, CLAW_HEIGHT, CLAW_REACH);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::canClaw)) {
			struck = true;
			// Un coup reçu juste avant ne protège pas de celui-ci
			victim.damageCooldownTime = 0;
			if (victim.hurtServer(level, damageSources().mobAttack(this), CLAW_DAMAGE)) {
				playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.7F);
				push(level, victim, CLAW_KNOCKBACK);
			}
		}
	}

	/** Un bouclier arrête l'essentiel du coup, mais ses griffes passent quand même un peu. */
	@Override
	protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
		super.blockedByItem(defender, source, damage, fullyBlocked);
		if (action() == HunterAction.POUNCE && fullyBlocked && level() instanceof ServerLevel level) {
			defender.damageCooldownTime = 0;
			defender.hurtServer(level, damageSources().source(PIERCING, this), PIERCING_DAMAGE);
			push(level, defender, CLAW_KNOCKBACK / 2.0);
		}
	}

	private void push(ServerLevel level, LivingEntity victim, double strength) {
		Vec3 away = position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(strength);
		victim.setDeltaMovement(away.x, 0.3, away.z);
		victim.syncVelocity = true;
		level.sendParticles(CYAN_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.35, 0.4, 0.35, 0.0);
		level.sendParticles(ORANGE_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 8, 0.35, 0.4, 0.35, 0.0);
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

	// ---- Soul Wave

	private void tickStomp(ServerLevel level) {
		LivingEntity target = getTarget();
		if (actionTicks < RELEASE && target != null) {
			turnTo(target, 12.0F);
		}
		if (actionTicks == JUMP) {
			playSound(SoundEvents.BREEZE_JUMP, 1.0F, 1.1F);
		}
		if (actionTicks >= JUMP && actionTicks < SLAM) {
			float before = (actionTicks - JUMP) / (float) (SLAM - JUMP);
			float after = (actionTicks + 1 - JUMP) / (float) (SLAM - JUMP);
			setDeltaMovement(0.0, JUMP_HEIGHT * (arch(after) - arch(before)), 0.0);
			resetFallDistance();
		} else if (actionTicks == RELEASE) {
			playSound(SoundEvents.MACE_SMASH_GROUND, 1.0F, 0.9F);
			playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.8F);
			level.sendParticles(ParticleTypes.SOUL, getX(), getY(0.1), getZ(), 10, 0.7, 0.1, 0.7, 0.05);
			SoulWave.send(level, this, position(), yBodyRot);
		}
	}

	/** Il ne marche pendant aucune de ses actions. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != HunterAction.NONE;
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
		return SoundEvents.HOGLIN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.HOGLIN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.HOGLIN_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.5F;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOOL_STEP, 0.3F, 1.2F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Hunter>("main", SMOOTH, Hunter::animate));
	}

	private static PlayState animate(AnimationTest<Hunter> test) {
		Hunter hunter = test.animatable();
		HunterAction action = hunter.action();
		boolean attacking = action == HunterAction.POUNCE || action == HunterAction.LASSO || action == HunterAction.SOUL_STOMP;
		test.controller().setTransitionTicks(attacking ? SNAPPY : SMOOTH);
		test.setControllerSpeed(1.0F);
		return test.setAndContinue(switch (action) {
			case POUNCE -> ATTACK;
			case LASSO -> LASSO_ATTACK;
			case SOUL_STOMP -> SOUL_STOMP;
			case STUN -> STUN;
			case NONE -> hunter.locomotion(test);
		});
	}

	/** Les jambes vont plus ou moins vite selon la vitesse réelle. */
	private RawAnimation locomotion(AnimationTest<Hunter> test) {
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
