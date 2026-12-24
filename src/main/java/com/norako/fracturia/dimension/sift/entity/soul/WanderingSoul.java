package com.norako.fracturia.dimension.sift.entity.soul;

import com.norako.fracturia.dimension.sift.soul.SoulReserve;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import com.norako.fracturia.registry.FracturiaParticles;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Une âme à ramasser en la touchant. Les âmes sauvages errent pendant l'Endurance, puis s'effacent.
 * Celles d'un mob tué restent cinq minutes, quelle que soit la marée.
 * Celles d'un joueur mort l'attendent, sans limite de temps, là où il est tombé.
 */
public final class WanderingSoul extends Entity {
	public static final int FADE_TICKS = 20;
	private static final EntityDataAccessor<Integer> SOULS = SynchedEntityData.defineId(WanderingSoul.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(WanderingSoul.class, EntityDataSerializers.BOOLEAN);

	private static final int RELEASED_LIFETIME = 6000;
	private static final double FOLLOW_RANGE = 5.0;
	private static final double FOLLOW_PULL = 0.09;
	private static final double WANDER_SPEED = 0.035;
	private static final double CLIMB_SPEED = 0.07;
	private static final double HOVER_HEIGHT = 1.1;
	private static final double DRAG = 0.86;
	private static final double FORGET_RANGE = 80.0;
	private static final int CHECK_INTERVAL = 20;
	private static final int FADE_CHANCE = 4;
	private static final int WHISPER_CHANCE = 500;
	private static final int TRAIL_CHANCE = 12;

	/** Le joueur à qui appartiennent ces âmes, ou rien pour une âme sauvage. */
	private @Nullable UUID owner;
	/** L'endroit où ces âmes attendent leur joueur. */
	private @Nullable Vec3 home;
	/** Ticks qui restent aux âmes libérées par un mob, 0 pour les autres. */
	private int lifetime;
	private float heading;
	private int fadeTicks;

	public WanderingSoul(EntityType<? extends WanderingSoul> type, Level level) {
		super(type, level);
		setNoGravity(true);
		heading = random.nextFloat() * Mth.TWO_PI;
	}

	/** Une âme sauvage. */
	public static WanderingSoul wild(ServerLevel level, Vec3 position) {
		WanderingSoul soul = new WanderingSoul(FracturiaEntities.SOUL, level);
		soul.setPos(position);
		return soul;
	}

	/** Les âmes que libère un mob en mourant. */
	public static WanderingSoul released(ServerLevel level, Entity dead, int souls) {
		WanderingSoul soul = wild(level, dead.position().add(0.0, dead.getBbHeight() * 0.5, 0.0));
		soul.entityData.set(SOULS, souls);
		soul.lifetime = RELEASED_LIFETIME;
		return soul;
	}

	/** Les âmes qu'un joueur laisse en mourant. */
	public static WanderingSoul lost(ServerPlayer player, int souls) {
		WanderingSoul soul = new WanderingSoul(FracturiaEntities.SOUL, player.level());
		soul.setPos(player.position().add(0.0, 0.5, 0.0));
		soul.owner = player.getUUID();
		soul.home = soul.position();
		soul.entityData.set(SOULS, souls);
		return soul;
	}

	public int souls() {
		return entityData.get(SOULS);
	}

	public boolean isWild() {
		return owner == null && lifetime == 0;
	}

	public boolean isFading() {
		return entityData.get(FADING);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SOULS, 1);
		builder.define(FADING, false);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			tickServer(level);
		} else {
			if (isFading()) {
				fadeTicks++;
			}
			if (random.nextInt(TRAIL_CHANCE) == 0) {
				level().addParticle(FracturiaParticles.SIFT_MOTE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, 0.0, 0.0);
			}
		}
	}

	private void tickServer(ServerLevel level) {
		if (isFading()) {
			if (++fadeTicks >= FADE_TICKS) {
				discard();
			}
			return;
		}
		if (lifetime > 0 && --lifetime == 0) {
			entityData.set(FADING, true);
			return;
		}
		if (isWild() && tickCount % CHECK_INTERVAL == 0 && !canStay(level)) {
			return;
		}
		Player player = level.getNearestPlayer(getX(), getY(), getZ(), FOLLOW_RANGE, this::canBeTakenBy);
		Vec3 movement;
		if (player != null) {
			Vec3 toPlayer = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0).subtract(position());
			double closeness = 1.0 - Math.min(1.0, toPlayer.length() / FOLLOW_RANGE);
			movement = getDeltaMovement().scale(DRAG).add(toPlayer.normalize().scale(FOLLOW_PULL * (0.25 + closeness)));
		} else {
			movement = getDeltaMovement().lerp(home == null ? wander(level) : waitAt(home), 0.1);
		}
		// Attirée par un joueur, l'âme traverse les blocs.
		noPhysics = player != null;
		setDeltaMovement(movement);
		move(MoverType.SELF, movement);
		if (horizontalCollision) {
			heading += Mth.HALF_PI + random.nextFloat();
		}
		if (random.nextInt(WHISPER_CHANCE) == 0) {
			playSound(SoundEvents.SOUL_ESCAPE.value(), 0.5F, 0.9F + random.nextFloat() * 0.3F);
		}
	}

	/** Une âme sauvage s'efface peu après la fin de l'Endurance, et disparaît si tout le monde est loin. */
	private boolean canStay(ServerLevel level) {
		if (!level.hasNearbyAlivePlayer(getX(), getY(), getZ(), FORGET_RANGE)) {
			discard();
			return false;
		}
		if (!level.environmentAttributes().getValue(FracturiaEnvironmentAttributes.SOULS_AWAKE, blockPosition()) && random.nextInt(FADE_CHANCE) == 0) {
			entityData.set(FADING, true);
			return false;
		}
		return true;
	}

	/** Erre sans but, un peu au-dessus du sol. */
	private Vec3 wander(ServerLevel level) {
		heading += (random.nextFloat() - 0.5F) * 0.25F;
		int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ());
		double height = ground + HOVER_HEIGHT + Mth.sin(tickCount * 0.05F) * 0.5;
		return new Vec3(Mth.cos(heading) * WANDER_SPEED, Mth.clamp((height - getY()) * 0.08, -CLIMB_SPEED, CLIMB_SPEED), Mth.sin(heading) * WANDER_SPEED);
	}

	/** Reste sur place, en montant et descendant doucement. */
	private Vec3 waitAt(Vec3 place) {
		Vec3 back = place.add(0.0, Mth.sin(tickCount * 0.05F) * 0.2, 0.0).subtract(position()).scale(0.1);
		return back.length() > CLIMB_SPEED ? back.normalize().scale(CLIMB_SPEED) : back;
	}

	private boolean canBeTakenBy(Entity entity) {
		if (!(entity instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive() || owner != null && !owner.equals(player.getUUID())) {
			return false;
		}
		SoulReserve reserve = Souls.get(player);
		return reserve.souls() < reserve.capacity();
	}

	@Override
	public void playerTouch(Player player) {
		if (!(level() instanceof ServerLevel level) || isFading() || isRemoved() || !canBeTakenBy(player)) {
			return;
		}
		int left = souls() - Souls.add((ServerPlayer) player, souls());
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.3F + random.nextFloat() * 0.4F);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
		for (int spark = 0; spark < 5; spark++) {
			// Avec un nombre de zéro, les trois valeurs suivantes sont l'élan d'une seule particule.
			level.sendParticles(FracturiaParticles.SIFT_MOTE, getRandomX(1.0), getRandomY(), getRandomZ(1.0), 0, 0.0, 0.08, 0.0, 1.0);
		}
		if (left > 0) {
			entityData.set(SOULS, left);
		} else {
			discard();
		}
	}

	/** Opacité, de 0 à 1 : l'âme apparaît et s'efface en douceur. */
	public float opacity(float partialTick) {
		float fadeIn = Math.min(1.0F, (tickCount + partialTick) / FADE_TICKS);
		return isFading() ? Math.max(0.0F, 1.0F - (fadeTicks + partialTick) / FADE_TICKS) : fadeIn;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt("Souls", souls());
		output.putInt("Lifetime", lifetime);
		output.storeNullable("Owner", UUIDUtil.CODEC, owner);
		output.storeNullable("Home", Vec3.CODEC, home);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(SOULS, Math.max(1, input.getIntOr("Souls", 1)));
		lifetime = input.getIntOr("Lifetime", 0);
		owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		home = input.read("Home", Vec3.CODEC).orElse(null);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	/** Petite, mais lumineuse : on la voit de loin. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 96.0 * 96.0;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean ignoreExplosion(Explosion explosion) {
		return true;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	/** Une âme ne quitte pas sa dimension. */
	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}
}
