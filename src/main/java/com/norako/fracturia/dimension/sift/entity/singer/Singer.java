package com.norako.fracturia.dimension.sift.entity.singer;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.norako.fracturia.dimension.sift.entity.SiftersSpawning;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolemBurrow;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoRefuge;
import com.norako.fracturia.dimension.sift.entity.echo_golem.WildEchoGolem;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Singer : le créateur des Echo Golems. Pacifique, il vit avec eux dans l'Echo Den, chante et danse avec eux, et en crée
 * de temps en temps un nouveau. Sans golem près de lui, il est triste : un joueur peut alors lui offrir des âmes.
 */
public final class Singer extends PathfinderMob implements GeoEntity {
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Singer.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> LONELY = SynchedEntityData.defineId(Singer.class, EntityDataSerializers.BOOLEAN);

	/** Sans golem à cette distance, il est triste. Ceux qui y sont dansent avec lui. */
	private static final double GROUP_RANGE = 16.0;
	private static final int GROUP_CHECK = 20;
	private static final int HOME_RADIUS = 14;

	/** Une chance sur tant, à chaque tick. */
	private static final int SING_RARITY = 1800;
	private static final int DANCE_RARITY = 2400;

	/** Temps entre deux naissances : de cinq à dix minutes. La première peut arriver plus tôt. */
	private static final int MIN_CREATION_DELAY = 6000;
	private static final int MAX_CREATION_DELAY = 12000;
	private static final int FIRST_CREATION_DELAY = 1200;
	/** Il ne crée un golem que si un joueur peut le voir. */
	private static final double WITNESS_RANGE = 24.0;
	/** Ce qu'un joueur lui offre pour qu'il en crée un tout de suite. */
	private static final int SOULS_NEEDED = 10;
	private static final int GIFT_FLIGHT = 12;

	/** Combien vivent au même endroit, au plus : en surface et dans les grottes. */
	private static final int MAX_NEARBY = 2;
	private static final int MAX_IN_CAVES = 1;
	/** Il accompagne un nouveau groupe de golems s'il n'y a pas d'autre Singer à cette distance. */
	private static final double ALONE_RANGE = 40.0;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation IDLE_SAD = RawAnimation.begin().thenLoop("idle_sad");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation SING = RawAnimation.begin().thenPlayAndHold("sing");
	private static final RawAnimation DANCE = RawAnimation.begin().thenPlayAndHold("dance");
	private static final int SMOOTH = 7;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final SingerCreation creation = new SingerCreation(this);
	private int actionTicks;
	/** Moment (temps de jeu) où il pourra de nouveau créer un golem de lui-même. */
	private long nextCreation;

	public Singer(EntityType<? extends Singer> type, Level level) {
		super(type, level);
		nextCreation = level.getGameTime() + random.nextIntBetweenInclusive(FIRST_CREATION_DELAY, MIN_CREATION_DELAY);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 30.0)
			.add(Attributes.MOVEMENT_SPEED, 0.16)
			.add(Attributes.STEP_HEIGHT, 1.0);
	}

	/** Seul, il apparaît dans le Singer's Meadow. Dans l'Echo Den, il arrive avec un groupe de golems. */
	public static boolean checkSpawnRules(EntityType<Singer> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkMobSpawnRules(type, level, reason, pos, random)
			&& (reason != EntitySpawnReason.NATURAL || level.getBiome(pos).is(FracturiaTags.SINGER_HOMES)
				&& SiftersSpawning.canSettle(Singer.class, level, pos, MAX_NEARBY, MAX_IN_CAVES));
	}

	/** Un groupe de golems qui apparaît vient avec son Singer. */
	public static void accompany(ServerLevel level, WildEchoGolem golem) {
		if (!level.getEntitiesOfClass(Singer.class, golem.getBoundingBox().inflate(ALONE_RANGE)).isEmpty()) {
			return;
		}
		Singer singer = FracturiaEntities.SINGER.create(level, EntitySpawnReason.NATURAL);
		if (singer == null) {
			return;
		}
		singer.setPos(golem.position());
		EchoGolemBurrow.findExit(level, singer, golem.getRandom().nextFloat() * Mth.TWO_PI, 3.0F, 6.0F).ifPresent(place -> {
			singer.snapTo(place.x, place.y, place.z, golem.getYRot(), 0.0F);
			singer.finalizeSpawn(level, level.getCurrentDifficultyAt(singer.blockPosition()), EntitySpawnReason.NATURAL, null);
			level.addFreshEntity(singer);
		});
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		settle(blockPosition());
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	/** Il se promène autour de cet endroit. */
	void settle(BlockPos home) {
		setHomeTo(home, HOME_RADIUS);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.8));
		goalSelector.addGoal(4, new SingerJoinGolemsGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(ACTION, SingerAction.NONE.ordinal());
		entityData.define(LONELY, false);
	}

	// ---- Actions

	public SingerAction action() {
		return SingerAction.values()[entityData.get(ACTION)];
	}

	public boolean isLonely() {
		return entityData.get(LONELY);
	}

	private void begin(SingerAction action) {
		actionTicks = 0;
		getNavigation().stop();
		entityData.set(ACTION, action.ordinal());
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action() != SingerAction.NONE;
	}

	@Override
	public void aiStep() {
		if (level() instanceof ServerLevel level && isAlive()) {
			if (tickCount % GROUP_CHECK == 0) {
				entityData.set(LONELY, EchoRefuge.nearestGolem(this, GROUP_RANGE) == null);
			}
			if (action() == SingerAction.NONE) {
				chooseAction(level);
			} else {
				tickAction(level);
			}
		}
		super.aiStep();
	}

	private void chooseAction(ServerLevel level) {
		if (!onGround() || isPanicking()) {
			return;
		}
		if (level.getGameTime() >= nextCreation && tickCount % GROUP_CHECK == 0 && isWatched(level) && SingerCreation.hasRoom(this)) {
			create(level);
		} else if (!isLonely() && getNavigation().isDone()) {
			if (random.nextInt(SING_RARITY) == 0) {
				sing();
			} else if (random.nextInt(DANCE_RARITY) == 0) {
				danceTogether();
			}
		}
	}

	private void tickAction(ServerLevel level) {
		SingerAction action = action();
		actionTicks++;
		if (action.isSinging()) {
			SingerSong.tick(level, this, actionTicks);
		}
		if (action == SingerAction.CREATE) {
			creation.tick(level, actionTicks);
		}
		if (actionTicks >= action.ticks()) {
			if (action == SingerAction.CREATE) {
				danceTogether();
			} else {
				begin(SingerAction.NONE);
			}
		}
	}

	/** Il chante, et les golems proches dansent. */
	public void sing() {
		if (action() == SingerAction.NONE && !isPanicking()) {
			begin(SingerAction.SING);
			EchoRefuge.golemsAround(this, GROUP_RANGE).forEach(WildEchoGolem::joinDance);
		}
	}

	private void danceTogether() {
		begin(SingerAction.DANCE);
		EchoRefuge.golemsAround(this, GROUP_RANGE).forEach(WildEchoGolem::joinDance);
	}

	/** Les golems dansent : il les accompagne. */
	public void joinDance() {
		if (action() == SingerAction.NONE && !isPanicking()) {
			begin(SingerAction.DANCE);
		}
	}

	// ---- La création d'un golem

	private boolean isWatched(ServerLevel level) {
		return level.getNearestPlayer(getX(), getY(), getZ(), WITNESS_RANGE, false) != null;
	}

	private boolean create(ServerLevel level) {
		if (!creation.prepare(level)) {
			return false;
		}
		nextCreation = level.getGameTime() + random.nextIntBetweenInclusive(MIN_CREATION_DELAY, MAX_CREATION_DELAY);
		begin(SingerAction.CREATE);
		return true;
	}

	/** Seul, il accepte les âmes d'un joueur et crée un golem aussitôt. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || !isLonely() || action() != SingerAction.NONE) {
			return super.mobInteract(player, hand);
		}
		if (level() instanceof ServerLevel level && player instanceof ServerPlayer giver) {
			boolean free = player.hasInfiniteMaterials();
			if (!free && Souls.get(player).souls() < SOULS_NEEDED) {
				player.sendOverlayMessage(Component.translatable("entity.fracturia.singer.needs_souls", SOULS_NEEDED));
				playSound(SoundEvents.ALLAY_HURT, 0.6F, 0.7F);
			} else if (create(level)) {
				if (!free) {
					Souls.remove(giver, SOULS_NEEDED);
				}
				level.sendParticles(new VibrationParticleOption(new EntityPositionSource(this, getBbHeight() * 0.5F), GIFT_FLIGHT),
					player.getX(), player.getY(0.6), player.getZ(), 5, 0.2, 0.2, 0.2, 0.0);
				playSound(SoundEvents.ALLAY_ITEM_GIVEN, 1.0F, 0.9F);
			} else {
				player.sendOverlayMessage(Component.translatable("entity.fracturia.singer.no_room"));
			}
		}
		return InteractionResult.SUCCESS;
	}

	// ---- Quand on le frappe

	/** Il s'enfuit, et ses golems plongent sous terre. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() != null) {
			begin(SingerAction.NONE);
			WildEchoGolem.frighten(this, GROUP_RANGE);
		}
		return hurt;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("NextCreation", nextCreation);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		nextCreation = input.getLongOr("NextCreation", nextCreation);
	}

	// ---- Allure et sons

	/** Où se trouve à peu près sa bouche quand il chante. */
	Vec3 mouth() {
		return position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.3)).add(0.0, getBbHeight() * 0.9, 0.0);
	}

	void face(Vec3 place) {
		float yaw = (float) (Mth.atan2(place.z - getZ(), place.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public int getMaxHeadYRot() {
		return 60;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * (isLonely() ? 0.55F : 0.75F);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ALLAY_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ALLAY_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.ARMADILLO_STEP, 0.3F, 0.8F);
	}

	// ---- Animations

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Singer>("main", SMOOTH, Singer::animate));
	}

	private static PlayState animate(AnimationTest<Singer> test) {
		Singer singer = test.animatable();
		SingerAction action = singer.action();
		boolean walking = action == SingerAction.NONE && test.isMoving();
		test.setControllerSpeed(walking ? Mth.clamp(singer.walkAnimation.speed() * 5.0F, 0.9F, 2.5F) : 1.0F);
		return test.setAndContinue(switch (action) {
			case NONE -> walking ? WALK : singer.isLonely() ? IDLE_SAD : IDLE;
			case SING, CREATE -> SING;
			case DANCE -> DANCE;
		});
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
