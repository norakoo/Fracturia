package com.norako.fracturia.dimension.sift.entity.humbler_imago;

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
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.BurrowerDirt;
import com.norako.fracturia.dimension.sift.soul.SoulEvents;
import com.norako.fracturia.entity.boss.FracturiaBoss;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Humbler Imago, le boss colossal des Fredonneurs. Le bas de son corps reste dans le trou d'où il est sorti : il ne se déplace
 * jamais, il tourne sur place pour suivre les joueurs. Il n'apparaît pas tout seul : il faut le réveiller à l'autel de son terrier.
 */
public final class HumblerImago extends FracturiaBoss implements GeoEntity, Humbler {
	/** Le client dessine ce nom avec sa propre image. */
	public static final String NAME = "Humbler Imago, the Myriad";
	public static final Identifier BAR_STYLE = Fracturia.id("humbler_imago");
	/** Son modèle est dessiné à 20 pixels par bloc au lieu de 16. */
	public static final float SCALE = 0.8F;

	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HumblerImago.class, EntityDataSerializers.INT);
	/** Laquelle des façons de porter son attaque il a choisie. */
	private static final EntityDataAccessor<Integer> AIM = SynchedEntityData.defineId(HumblerImago.class, EntityDataSerializers.INT);
	/** -1 s'il tourne vers sa gauche, 1 vers sa droite, 0 sinon. */
	private static final EntityDataAccessor<Integer> TURNING = SynchedEntityData.defineId(HumblerImago.class, EntityDataSerializers.INT);

	private static final float[] PHASES = {0.5F};
	private static final int SOULS = 40;
	private static final int EXPERIENCE = 500;
	private static final float HELPLESS_DAMAGE = 1.5F;

	/** En degrés par tick : la vitesse à laquelle les pattes de l'animation restent plantées. */
	private static final float TURN_SPEED = 2.25F;
	private static final float ANGRY_TURN = 1.4F;

	/** Moments forts de son arrivée et de sa mort, en ticks. */
	private static final int[] SPAWN_CLAWS = {23, 31, 42, 46, 52, 54};
	/** Le voile qui ferme son trou est entièrement déchiré, juste avant qu'il sorte ses griffes. */
	private static final int SPAWN_TORN = 18;
	private static final int SPAWN_OUT = 59;
	private static final int SPAWN_LANDING = 69;
	private static final int SPAWN_ROAR = 82;
	private static final int DEATH_FALL = 68;
	private static final int DEATH_CRASH = 89;
	/** Il n'est plus dessiné à partir d'ici : la terre l'a recouvert. */
	public static final int DEATH_HIDDEN = 93;
	private static final int DEATH_CLOSED = 115;
	private static final int STUN_LANDING = 11;

	/** Pendant Myriad Stomps, il se traîne hors de son trou, puis y revient. */
	private static final int CRAWL_OUT = 60;
	private static final int CRAWL_BACK = 78;
	private static final int CRAWL_END = 94;
	private static final double CRAWL_DISTANCE = 4.5;
	/** Étourdi, son corps descend d'autant. */
	private static final double SLUMP = 0.9;

	/** Ce qui tombe dans son trou pendant le combat en est rejeté. */
	private static final double HOLE_RADIUS = 5.5;
	private static final double HOLE_DEPTH = 20.0;
	private static final double VEIL_RADIUS = 7.5;
	private static final float HOLE_DAMAGE = 6.0F;

	/** Où se posent ses pattes de devant et du milieu, vers la droite puis vers l'avant, en blocs. */
	private static final double[][] FEET = {{8.2, 5.2}, {-8.2, 5.2}, {8.9, 1.7}, {-8.9, 1.7}, {7.9, -4.0}, {-7.9, -4.0}};

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation TURN_LEFT = RawAnimation.begin().thenLoop("turn_left");
	private static final RawAnimation TURN_RIGHT = RawAnimation.begin().thenLoop("turn_right");
	private static final RawAnimation SPAWN = RawAnimation.begin().thenPlayAndHold("spawn");
	private static final RawAnimation MYRIAD = RawAnimation.begin().thenPlayAndHold("myriad");
	private static final RawAnimation STUN_FALL = RawAnimation.begin().thenPlayAndHold("stun_fall");
	private static final RawAnimation STUN = RawAnimation.begin().thenLoop("stun");
	private static final RawAnimation STUN_RISE = RawAnimation.begin().thenPlayAndHold("stun_rise");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	private static final Map<HumblerImagoAction, List<RawAnimation>> AIMED = aimedAnimations();
	private static final int SMOOTH = 5;
	private static final int SNAPPY = 2;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final ImagoBrain brain = new ImagoBrain(this);
	private final ImagoAttacks attacks = new ImagoAttacks(this);
	private final List<ImagoPart> parts = new ArrayList<>();
	private final BurrowerDirt dirt;
	private ImagoHole hole;
	private Vec3 home;
	private int actionTicks;

	public HumblerImago(EntityType<? extends HumblerImago> type, Level level) {
		super(type, level, BossEvent.BossBarColor.YELLOW);
		dirt = new BurrowerDirt(level);
		noPhysics = true;
		setNoGravity(true);
		lookControl = new LookControl(this) {
			@Override
			public void tick() {
			}
		};
	}

	private static Map<HumblerImagoAction, List<RawAnimation>> aimedAnimations() {
		Map<HumblerImagoAction, List<RawAnimation>> animations = new EnumMap<>(HumblerImagoAction.class);
		for (HumblerImagoAction action : HumblerImagoAction.values()) {
			animations.put(action, ImagoAim.of(action).stream().map(aim -> RawAnimation.begin().thenPlayAndHold(aim.animation())).toList());
		}
		return animations;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 400.0)
			.add(Attributes.ARMOR, 4.0)
			.add(Attributes.MOVEMENT_SPEED, 0.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.FOLLOW_RANGE, 52.0);
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, HumblerImagoAction.NONE.ordinal());
		entityData.define(AIM, 0);
		entityData.define(TURNING, 0);
	}

	/** Il arrive toujours en sortant de terre. */
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
		face(getYRot());
		begin(HumblerImagoAction.SPAWN, 0);
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	// ---- Boss

	@Override
	protected float[] phaseThresholds() {
		return PHASES;
	}

	@Override
	protected Identifier barStyle() {
		return BAR_STYLE;
	}

	/** Ses âmes ne sortent qu'une fois le trou rebouché. */
	@Override
	public int souls() {
		return 0;
	}

	// ---- Actions

	public HumblerImagoAction action() {
		return HumblerImagoAction.values()[entityData.get(ACTION)];
	}

	/** Temps écoulé depuis le début de l'action en cours. */
	public int actionTicks() {
		return actionTicks;
	}

	void begin(HumblerImagoAction action, int aim) {
		actionTicks = 0;
		entityData.set(AIM, aim);
		entityData.set(ACTION, action.ordinal());
	}

	/** La direction de son attaque en cours. */
	public ImagoAim aim() {
		List<ImagoAim> aims = ImagoAim.of(action());
		return aims.isEmpty() ? null : aims.get(Math.min(entityData.get(AIM), aims.size() - 1));
	}

	/** Vrai si ses ondes de feu blessent cette créature. */
	boolean canBurn(LivingEntity victim) {
		return attacks.canHarm(victim);
	}

	LivingEntity prey() {
		return brain.target();
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (ACTION.equals(data) && level().isClientSide()) {
			actionTicks = 0;
		}
	}

	@Override
	public void tick() {
		stayHome();
		super.tick();
		HumblerImagoAction action = action();
		if (action != HumblerImagoAction.NONE) {
			actionTicks++;
		}
		if (level() instanceof ServerLevel level) {
			tickServer(level, action);
		} else {
			dirt.tick();
			moveDirt(action);
		}
	}

	private void tickServer(ServerLevel level, HumblerImagoAction action) {
		if (getCustomName() == null) {
			bossEvent().setName(Component.literal(NAME));
		}
		if (!isAlive()) {
			return;
		}
		if (parts.isEmpty()) {
			for (ImagoPart.Shape shape : ImagoPart.Shape.values()) {
				parts.add(ImagoPart.attach(level, this, shape));
			}
		}
		brain.tick();
		attacks.tick(level, action, actionTicks);
		if (action == HumblerImagoAction.SPAWN) {
			tickSpawn(level);
		} else if (action == HumblerImagoAction.STUN_FALL && actionTicks == STUN_LANDING) {
			playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 4.0F, 0.5F);
			playSound(SoundEvents.RAVAGER_STUNNED, 4.0F, 0.6F);
		}
		rejectFromHole(level);
		if (action != HumblerImagoAction.NONE && action == action() && actionTicks >= action.ticks()) {
			begin(action.next(), 0);
		}
	}

	private void tickSpawn(ServerLevel level) {
		if (actionTicks <= SPAWN_TORN) {
			ImagoHole.tear(level, blockPosition(), VEIL_RADIUS * actionTicks / SPAWN_TORN);
		}
		for (int claw : SPAWN_CLAWS) {
			if (actionTicks == claw) {
				playSound(SoundEvents.MACE_SMASH_GROUND, 3.0F, 0.6F);
			}
		}
		if (actionTicks < SPAWN_OUT && actionTicks % 9 == 1) {
			playSound(SoundEvents.WARDEN_DIG, 3.0F, 0.6F);
		} else if (actionTicks == SPAWN_OUT) {
			playSound(SoundEvents.WARDEN_EMERGE, 4.0F, 0.8F);
		} else if (actionTicks == SPAWN_LANDING) {
			playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 5.0F, 0.4F);
		} else if (actionTicks == SPAWN_ROAR) {
			playSound(SoundEvents.RAVAGER_ROAR, 6.0F, 0.5F);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.6F);
		}
	}

	/** Un joueur tombé dans le trou serait hors du combat : il l'en rejette, et ça fait mal. */
	private void rejectFromHole(ServerLevel level) {
		AABB column = new AABB(getX() - HOLE_RADIUS, getY() - HOLE_DEPTH, getZ() - HOLE_RADIUS, getX() + HOLE_RADIUS, getY() - 1.5, getZ() + HOLE_RADIUS);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, column, attacks::canHarm)) {
			Vec3 way = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0);
			Vec3 out = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, yBodyRot) : way.normalize();
			victim.teleportTo(getX() + out.x * (HOLE_RADIUS + 4.0), getY() + 1.0, getZ() + out.z * (HOLE_RADIUS + 4.0));
			victim.hurtServer(level, damageSources().mobAttack(this), HOLE_DAMAGE);
			victim.push(out.x * 0.6, 0.4, out.z * 0.6);
			victim.syncVelocity = true;
			victim.resetFallDistance();
		}
	}

	// ---- Il ne bouge jamais

	private void stayHome() {
		if (home == null) {
			home = position();
		}
		setDeltaMovement(Vec3.ZERO);
		if (!level().isClientSide() && !position().equals(home)) {
			setPos(home);
		}
	}

	/** Une téléportation change sa place. */
	@Override
	public void snapTo(double x, double y, double z, float yRot, float xRot) {
		super.snapTo(x, y, z, yRot, xRot);
		home = null;
	}

	@Override
	public void move(MoverType type, Vec3 movement) {
	}

	@Override
	protected boolean isImmobile() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isInWall() {
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	/** Seul le serveur tourne son corps : le jeu ne l'aligne pas sur sa tête. */
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
				yBodyRot = getYRot();
			}
		};
	}

	private void face(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	public int turning() {
		return entityData.get(TURNING);
	}

	/**
	 * Tourne sur place.
	 *
	 * @param way  -1 vers sa gauche, 1 vers sa droite, 0 pour s'arrêter
	 * @param most ne pas tourner de plus que ça, en degrés
	 */
	void turn(int way, float most) {
		entityData.set(TURNING, way);
		if (way != 0) {
			float yaw = getYRot() + way * Math.min(most, turnSpeed());
			setYRot(yaw);
			setYBodyRot(yaw);
			if (tickCount % 9 == 0) {
				playSound(SoundEvents.ROOTED_DIRT_STEP, 2.0F, 0.4F);
			}
		}
	}

	private float turnSpeed() {
		return getPhase() > 0 ? TURN_SPEED * ANGRY_TURN : TURN_SPEED;
	}

	/** Tourne la tête à cet angle de son corps. */
	void lookAside(float angle, float speed) {
		setYHeadRot(yBodyRot + Mth.approachDegrees(Mth.wrapDegrees(yHeadRot - yBodyRot), angle, speed));
	}

	// ---- Repères autour de lui

	/** Un point du sol, vers sa droite et devant lui, en blocs. */
	public Vec3 point(double right, double ahead) {
		Vec3 front = Vec3.directionFromRotation(0.0F, yBodyRot);
		Vec3 side = Vec3.directionFromRotation(0.0F, yBodyRot + 90.0F);
		return position().add(front.scale(ahead)).add(side.scale(right));
	}

	/** Un point du sol à cet angle de son corps, positif vers sa droite. */
	public Vec3 around(float angle, double distance) {
		return position().add(Vec3.directionFromRotation(0.0F, yBodyRot + angle).scale(distance));
	}

	/** Où se pose une de ses six grandes pattes : devant, au milieu, derrière, la droite d'abord. */
	public Vec3 foot(int index) {
		return point(FEET[index][0], FEET[index][1] + crawl());
	}

	/** De combien il s'est traîné vers l'avant, en blocs. */
	public double crawl() {
		if (action() != HumblerImagoAction.MYRIAD_STOMPS) {
			return 0.0;
		}
		double out = Mth.clamp((actionTicks - 17.0) / (CRAWL_OUT - 17.0), 0.0, 1.0);
		double back = Mth.clamp((actionTicks - CRAWL_BACK) / (double) (CRAWL_END - CRAWL_BACK), 0.0, 1.0);
		return CRAWL_DISTANCE * out * (1.0 - back);
	}

	/** De combien son corps est affaissé, en blocs. */
	double slump() {
		return action().isHelpless() ? SLUMP : 0.0;
	}

	// ---- Dégâts et mort

	/** Il est intouchable tant qu'il n'est pas sorti de terre, et plus fragile quand il s'effondre. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean always = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
		if (!always && (action() == HumblerImagoAction.SPAWN || source.is(DamageTypeTags.IS_DROWNING) || source.getEntity() instanceof Humbler)) {
			return false;
		}
		return super.hurtServer(level, source, action().isHelpless() ? damage * HELPLESS_DAMAGE : damage);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel level && dead) {
			begin(HumblerImagoAction.DEATH, 0);
			level.getEntitiesOfClass(CarapaceTurret.class, getBoundingBox().inflate(48.0)).forEach(CarapaceTurret::burrow);
			level.getEntitiesOfClass(ImagoCrystal.class, getBoundingBox().inflate(48.0)).forEach(Entity::discard);
		}
	}

	/** Il recule, tombe, et le trou se rebouche sur lui. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (action() != HumblerImagoAction.DEATH) {
			begin(HumblerImagoAction.DEATH, 0);
		}
		if (actionTicks == DEATH_FALL) {
			playSound(SoundEvents.RAVAGER_ROAR, 5.0F, 0.4F);
		} else if (actionTicks == DEATH_CRASH) {
			playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 5.0F, 0.3F);
			hole = new ImagoHole(level, blockPosition());
		} else if (actionTicks > DEATH_CRASH && actionTicks <= DEATH_CLOSED && hole != null) {
			hole.fill(level, (actionTicks - DEATH_CRASH) / (float) (DEATH_CLOSED - DEATH_CRASH));
			if (actionTicks % 5 == 0) {
				playSound(SoundEvents.ROOTED_DIRT_BREAK, 4.0F, 0.4F);
			}
		} else if (actionTicks >= HumblerImagoAction.DEATH.ticks()) {
			Vec3 mound = position().add(0.0, 2.0, 0.0);
			ExperienceOrb.award(level, mound, EXPERIENCE);
			SoulEvents.release(level, this, SOULS);
			remove(RemovalReason.KILLED);
		}
	}

	// ---- Terre remuée, côté client

	/** Les mottes qui volent autour de lui. */
	public BurrowerDirt dirt() {
		return dirt;
	}

	private void moveDirt(HumblerImagoAction action) {
		switch (action) {
			case SPAWN -> {
				for (int i = 0; i < SPAWN_CLAWS.length; i++) {
					if (actionTicks == SPAWN_CLAWS[i]) {
						double side = i % 2 == 0 ? 1.0 : -1.0;
						dirt.burst(point(side * (i < 2 ? 3.1 : 6.0), i < 2 ? 6.6 : i < 4 ? 2.0 : -2.8), 14, 0.9, 0.16, 0.32, 0.4F);
					}
				}
				if (actionTicks < SPAWN_OUT && actionTicks % 3 == 0) {
					rim(6, 0.08, 0.3, 0.4F);
				} else if (actionTicks == SPAWN_OUT) {
					rim(90, 0.32, 0.8, 0.75F);
				} else if (actionTicks == SPAWN_LANDING) {
					for (int i = 0; i < FEET.length; i++) {
						dirt.burst(foot(i), 16, 1.2, 0.24, 0.3, 0.45F);
					}
				}
			}
			case LIMB_IMPACT -> {
				if (actionTicks == ImagoAttacks.IMPACT_HIT) {
					ImagoAim aim = aim();
					Vec3 at = around(aim.angle(), aim.distance());
					dirt.mound(at, 1.6, 22, 60);
					dirt.burst(at, 50, 1.2, 0.34, 0.6, 0.5F);
				}
			}
			case MYRIAD_STOMPS -> {
				if (actionTicks >= ImagoAttacks.MYRIAD_START && actionTicks <= ImagoAttacks.MYRIAD_END && actionTicks % 2 == 0) {
					dirt.burst(foot(random.nextInt(FEET.length)), 7, 1.1, 0.2, 0.36, 0.42F);
				}
			}
			case STUN_FALL -> {
				if (actionTicks == STUN_LANDING) {
					for (int i = 0; i < FEET.length; i++) {
						dirt.burst(foot(i).lerp(point(0.0, 6.0), 0.35), 8, 1.4, 0.24, 0.24, 0.42F);
					}
				}
			}
			case DEATH -> {
				if (actionTicks > 28 && actionTicks < DEATH_FALL && actionTicks % 4 == 0) {
					rim(5, 0.1, 0.24, 0.38F);
				} else if (actionTicks == DEATH_CRASH) {
					rim(80, 0.12, 0.7, 0.8F);
				} else if (actionTicks > DEATH_CRASH && actionTicks < DEATH_CLOSED) {
					rim(5, -0.2, 0.34, 0.7F);
				} else if (actionTicks == DEATH_CLOSED) {
					rim(40, 0.3, 0.3, 0.5F);
				}
			}
			default -> {
			}
		}
	}

	/** Des mottes tout autour du trou. */
	private void rim(int count, double out, double up, float size) {
		for (int i = 0; i < count; i++) {
			float angle = random.nextFloat() * 360.0F;
			Vec3 way = Vec3.directionFromRotation(0.0F, angle);
			dirt.burst(position().add(way.scale(HOLE_RADIUS + 1.3)), 1, 0.4, out, up, size);
		}
	}

	// ---- Allure et sons

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 160.0 * 160.0;
	}

	@Override
	protected float getSoundVolume() {
		return 4.0F;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.5F;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return action() == HumblerImagoAction.NONE ? SoundEvents.SNIFFER_IDLE : null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.RAVAGER_DEATH;
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<HumblerImago>("main", SMOOTH, HumblerImago::animate));
	}

	private static PlayState animate(AnimationTest<HumblerImago> test) {
		HumblerImago imago = test.animatable();
		HumblerImagoAction action = imago.action();
		test.controller().setTransitionTicks(switch (action) {
			case SPAWN, STUN, STUN_RISE -> 0;
			case NONE -> SMOOTH;
			default -> SNAPPY;
		});
		boolean turning = action == HumblerImagoAction.NONE && imago.turning() != 0;
		test.setControllerSpeed(turning ? imago.turnSpeed() / TURN_SPEED : 1.0F);
		return test.setAndContinue(switch (action) {
			case NONE -> turning ? imago.turning() < 0 ? TURN_LEFT : TURN_RIGHT : IDLE;
			case SPAWN -> SPAWN;
			case LIMB_IMPACT, FLICK, TOXIC_SPRAY -> AIMED.get(action).get(Math.min(imago.entityData.get(AIM), AIMED.get(action).size() - 1));
			case MYRIAD_STOMPS -> MYRIAD;
			case STUN_FALL -> STUN_FALL;
			case STUN -> STUN;
			case STUN_RISE -> STUN_RISE;
			case DEATH -> DEATH;
		});
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
