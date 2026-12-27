package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Le grand nuage de spores : il sort du dos de l'Imago, passe par-dessus lui et retombe là où se trouvait sa cible. */
public final class SporeBreath extends Entity {
	/** D'où il part, compté depuis l'endroit où il retombe. */
	private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(SporeBreath.class, EntityDataSerializers.VECTOR3);

	/** Les bouffées partent l'une après l'autre pendant ce temps, en ticks, et volent chacune aussi longtemps que FLIGHT. */
	public static final int RELEASE = 22;
	public static final int FLIGHT = 27;
	public static final int LIFE = 110;
	public static final int FADE = 14;
	public static final float RADIUS = 5.0F;
	public static final float HEIGHT = 2.6F;
	/** Hauteur de la voûte que fait le nuage au-dessus de l'Imago. */
	public static final float ARCH = 6.5F;

	private static final Vec3 BACK = new Vec3(0.0, 5.6, 0.0);
	private static final int POISON_TICKS = 100;
	private static final int EFFECT_INTERVAL = 5;
	/** Pendant le vol, on est aussi touché en traversant les bouffées. */
	private static final double STREAM_RADIUS = 2.2;

	private HumblerImago source;

	public SporeBreath(EntityType<? extends SporeBreath> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void release(ServerLevel level, HumblerImago source, Vec3 target) {
		SporeBreath breath = new SporeBreath(FracturiaEntities.SPORE_BREATH, level);
		breath.source = source;
		breath.setPos(target);
		breath.entityData.set(ORIGIN, source.position().add(BACK).subtract(target).toVector3f());
		level.addFreshEntity(breath);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(ORIGIN, new Vector3f());
	}

	public Vector3f origin() {
		return new Vector3f(entityData.get(ORIGIN));
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (tickCount == FLIGHT) {
			playSound(SoundEvents.BREEZE_LAND, 2.0F, 0.5F);
		}
		if (tickCount >= LIFE || source == null) {
			discard();
		} else if (tickCount % EFFECT_INTERVAL == 0 && tickCount < LIFE - FADE) {
			AABB cloud = new AABB(position(), position()).inflate(RADIUS, 0.0, RADIUS).expandTowards(0.0, HEIGHT, 0.0);
			if (tickCount >= FLIGHT - 4) {
				level.getEntitiesOfClass(LivingEntity.class, cloud, this::isInside).forEach(this::poison);
			}
			if (tickCount < FLIGHT + RELEASE) {
				Vec3 stream = stream(Math.min(1.0F, tickCount / (float) FLIGHT));
				level.getEntitiesOfClass(LivingEntity.class, new AABB(stream, stream).inflate(STREAM_RADIUS), source::canBurn).forEach(this::poison);
			}
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 1.0, getZ(), 2, RADIUS / 2.0, 0.6, RADIUS / 2.0, 0.0);
		}
	}

	/** Où en est le milieu du nuage à cet instant de son vol, de 0 à 1. */
	private Vec3 stream(float way) {
		Vector3f origin = origin();
		double eased = way * way * (3.0 - 2.0 * way);
		return position().add(new Vec3(origin).scale(1.0 - eased)).add(0.0, ARCH * 4.0 * way * (1.0 - way), 0.0);
	}

	private boolean isInside(LivingEntity victim) {
		return source.canBurn(victim) && victim.position().subtract(position()).horizontalDistance() <= RADIUS;
	}

	/** Un poison renouvelé sans cesse ne blesserait jamais : on attend qu'il ait presque fini. */
	private void poison(LivingEntity victim) {
		MobEffectInstance current = victim.getEffect(MobEffects.POISON);
		if (victim.isAffectedByPotions() && (current == null || current.endsWithin(POISON_TICKS / 2))) {
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 1), source);
		}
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
