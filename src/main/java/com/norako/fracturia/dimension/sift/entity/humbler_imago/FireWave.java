package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTriggers;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Un anneau de feu qui s'élargit au ras du sol. On l'évite en sautant au moment où il passe. */
public final class FireWave extends Entity {
	private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(FireWave.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> REACH = SynchedEntityData.defineId(FireWave.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(FireWave.class, EntityDataSerializers.FLOAT);

	private static final float DAMAGE = 5.0F;
	private static final int FIRE_TICKS = 40;
	/** Épaisseur de l'anneau, et hauteur à partir de laquelle on passe au-dessus. */
	private static final double THICKNESS = 0.45;
	private static final double CLEARANCE = 0.55;
	private static final double BELOW = 1.6;
	private static final double PUSH = 0.35;

	private final Set<Entity> burnt = new HashSet<>();
	private LivingEntity source;
	private Predicate<LivingEntity> victims;

	public FireWave(EntityType<? extends FireWave> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/**
	 * @param speed  en blocs par tick
	 * @param reach  rayon auquel il s'éteint
	 * @param height hauteur des flammes, en blocs
	 */
	static void spread(ServerLevel level, HumblerImago source, Vec3 at, double speed, double reach, double height) {
		spread(level, source, source::canBurn, at, speed, reach, height);
	}

	/** @param victims ceux que l'onde peut brûler */
	public static void spread(ServerLevel level, LivingEntity source, Predicate<LivingEntity> victims, Vec3 at, double speed, double reach, double height) {
		FireWave wave = new FireWave(FracturiaEntities.FIRE_WAVE, level);
		wave.source = source;
		wave.victims = victims;
		wave.setPos(at);
		wave.entityData.set(SPEED, (float) speed);
		wave.entityData.set(REACH, (float) reach);
		wave.entityData.set(HEIGHT, (float) height);
		level.addFreshEntity(wave);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(SPEED, 0.5F);
		entityData.define(REACH, 5.0F);
		entityData.define(HEIGHT, 1.0F);
	}

	public float radius(float partialTick) {
		return 0.4F + entityData.get(SPEED) * (tickCount + partialTick);
	}

	/** Part du chemin parcouru, de 0 à 1. */
	public float progress(float partialTick) {
		return radius(partialTick) / entityData.get(REACH);
	}

	public float height() {
		return entityData.get(HEIGHT);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		float radius = radius(0.0F);
		if (radius > entityData.get(REACH) || source == null) {
			discard();
			return;
		}
		DamageSource fire = source instanceof Player player ? damageSources().playerAttack(player) : damageSources().mobAttack(source);
		AABB around = new AABB(position(), position()).inflate(radius + 1.0, 3.0, radius + 1.0);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::touches)) {
			burnt.add(victim);
			if (victim.hurtServer(level, fire, DAMAGE)) {
				victim.igniteForTicks(FIRE_TICKS);
				Vec3 out = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(PUSH);
				victim.push(out.x, 0.25, out.z);
				victim.syncVelocity = true;
				// Un joueur n'en lance qu'avec la Carapace de l'Imago.
				if (source instanceof ServerPlayer player) {
					FracturiaTriggers.CARAPACE_WAVE_HIT.trigger(player);
				}
			}
		}
	}

	/** Touché s'il a les pieds dans les flammes quand elles passent sous lui. */
	private boolean touches(LivingEntity victim) {
		if (burnt.contains(victim) || !victims.test(victim)) {
			return false;
		}
		Vec3 way = victim.position().subtract(position());
		double away = way.horizontalDistance();
		double edge = THICKNESS + victim.getBbWidth() / 2.0;
		return way.y < CLEARANCE && way.y > -BELOW && away < radius(0.0F) + edge && away > radius(-1.0F) - edge;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 96.0 * 96.0;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}
}
