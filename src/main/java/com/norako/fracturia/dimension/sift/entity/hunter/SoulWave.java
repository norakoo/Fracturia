package com.norako.fracturia.dimension.sift.entity.hunter;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Soul Wave : un croissant d'âmes qui avance au ras du sol en grandissant. On l'évite en sautant au moment où il passe.
 * L'entité reste au point de départ, tournée vers là où l'onde s'en va : tout le reste se déduit de son âge.
 */
public final class SoulWave extends Entity {
	/** Demi-ouverture du croissant, en radians. */
	public static final float ARC = 0.5F;
	public static final int LIFE = 25;

	private static final float START_RADIUS = 0.5F;
	/** En blocs par tick. */
	private static final float SPEED = 0.33F;
	/** Hauteur des flammes au départ, puis à la fin. */
	private static final float START_HEIGHT = 0.28F;
	private static final float END_HEIGHT = 0.85F;

	private static final float DAMAGE = 3.0F;
	private static final double PUSH = 0.8;
	private static final double LIFT = 0.3;
	private static final double THICKNESS = 0.35;
	/** On passe au-dessus à partir de cette part de la hauteur des flammes. */
	private static final double CLEARANCE = 0.8;
	private static final double BELOW = 1.2;
	/** Une marche ne l'arrête pas, un mur si. */
	private static final double WALL = 1.1;

	private final Set<Entity> swept = new HashSet<>();
	private Hunter source;

	public SoulWave(EntityType<? extends SoulWave> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void send(ServerLevel level, Hunter source, Vec3 from, float yaw) {
		SoulWave wave = new SoulWave(FracturiaEntities.SOUL_WAVE, level);
		wave.source = source;
		wave.snapTo(from.x, from.y, from.z, yaw, 0.0F);
		level.addFreshEntity(wave);
	}

	/** Distance parcourue, en blocs. */
	public float radius(float partialTick) {
		return START_RADIUS + SPEED * (tickCount + partialTick);
	}

	/** De 0, au départ, à 1, quand elle s'éteint. */
	public float progress(float partialTick) {
		return Mth.clamp((tickCount + partialTick) / LIFE, 0.0F, 1.0F);
	}

	public float height(float partialTick) {
		return Mth.lerp(progress(partialTick), START_HEIGHT, END_HEIGHT);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (tickCount > LIFE || source == null || hitsWall(level)) {
			discard();
			return;
		}
		double reach = radius(0.0F) + 1.0;
		AABB around = new AABB(position(), position()).inflate(reach, 2.0, reach);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, this::touches)) {
			swept.add(victim);
			if (victim.hurtServer(level, damageSources().mobAttack(source), DAMAGE)) {
				Vec3 out = position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(PUSH);
				victim.setDeltaMovement(out.x, LIFT, out.z);
				victim.syncVelocity = true;
			}
		}
	}

	private boolean hitsWall(ServerLevel level) {
		Vec3 from = position().add(0.0, WALL, 0.0);
		Vec3 to = from.add(Vec3.directionFromRotation(0.0F, getYRot()).scale(radius(0.0F)));
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
	}

	/** Touché s'il a les pieds dans les flammes quand elles passent sous lui. */
	private boolean touches(LivingEntity victim) {
		if (victim == source || victim instanceof SiftCreature || !victim.isAlive() || victim.isSpectator() || swept.contains(victim)) {
			return false;
		}
		Vec3 way = position().vectorTo(victim.position());
		double away = way.horizontalDistance();
		double edge = THICKNESS + victim.getBbWidth() / 2.0;
		if (way.y > height(0.0F) * CLEARANCE || way.y < -BELOW || away > radius(0.0F) + edge || away < radius(-1.0F) - edge) {
			return false;
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot());
		double along = way.x * ahead.x + way.z * ahead.z;
		double aside = Math.abs(way.x * ahead.z - way.z * ahead.x) - victim.getBbWidth() / 2.0;
		return along > 0.0 && Math.atan2(aside, along) <= ARC;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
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
