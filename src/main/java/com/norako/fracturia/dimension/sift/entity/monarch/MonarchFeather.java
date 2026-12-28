package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Une plume du Monarch. Un simple éclat marque sa place pendant cinq secondes ; puis elle se forme, vise le joueur le plus proche
 * et file tout droit. Elle ne corrige pas sa route : il suffit de changer de direction quand elle part.
 */
public final class MonarchFeather extends Projectile {
	private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(MonarchFeather.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(MonarchFeather.class, EntityDataSerializers.BOOLEAN);

	/** Temps qu'elle met à se former puis à viser, en ticks. */
	public static final int FORMING = 22;
	private static final int FLIGHT = 50;
	/** En blocs par tick. */
	private static final double SPEED = 0.9;
	/** Elle anticipe cette part du chemin de sa cible. */
	private static final double LEAD = 0.5;
	private static final double SIGHT = 40.0;
	private static final float DAMAGE = 4.0F;

	private int flightTicks;

	public MonarchFeather(EntityType<? extends MonarchFeather> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	static void form(ServerLevel level, MonarchBody monarch, Vec3 at, int delay) {
		MonarchFeather feather = new MonarchFeather(FracturiaEntities.MONARCH_FEATHER, level);
		feather.setOwner(monarch);
		feather.setPos(at);
		feather.entityData.set(DELAY, delay);
		level.addFreshEntity(feather);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(DELAY, 0);
		entityData.define(FLYING, false);
	}

	public boolean isFlying() {
		return entityData.get(FLYING);
	}

	/** Temps écoulé depuis qu'elle a commencé à se former, en ticks. Négatif avant. */
	public float formingTime(float partialTick) {
		return tickCount + partialTick - entityData.get(DELAY);
	}

	/** Celui qu'elle vise. Le joueur fait le même calcul, pour la tourner du bon côté. */
	public @Nullable Player target() {
		return level().getNearestPlayer(getX(), getY(), getZ(), SIGHT, true);
	}

	public static Vec3 chest(Player player, float partialTick) {
		return player.getPosition(partialTick).add(0.0, player.getBbHeight() * 0.55, 0.0);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			tickServer(level);
		} else if (isFlying()) {
			setPos(position().add(getDeltaMovement()));
		}
	}

	private void tickServer(ServerLevel level) {
		if (!(getOwner() instanceof MonarchBody monarch) || !monarch.isAlive()) {
			vanish(level);
			return;
		}
		if (!isFlying()) {
			int forming = tickCount - entityData.get(DELAY);
			if (forming == 0) {
				playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 0.7F);
			} else if (forming >= FORMING) {
				launch(level);
			}
			return;
		}
		HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
		if (hit instanceof EntityHitResult touched && touched.getEntity() instanceof LivingEntity victim) {
			float before = MonarchAttacks.life(victim);
			if (victim.hurtServer(level, damageSources().mobProjectile(this, monarch), DAMAGE * monarch.power())) {
				MonarchAttacks.drain(level, monarch, victim, before);
			}
		}
		if (hit.getType() != HitResult.Type.MISS || ++flightTicks > FLIGHT) {
			setPos(hit.getLocation());
			vanish(level);
		} else {
			setPos(position().add(getDeltaMovement()));
		}
	}

	private void launch(ServerLevel level) {
		Player target = target();
		if (target == null) {
			vanish(level);
			return;
		}
		Vec3 way = chest(target, 1.0F).subtract(position());
		double lead = way.length() / SPEED * LEAD;
		Vec3 aim = way.add(target.getKnownMovement().multiply(lead, 0.0, lead));
		setDeltaMovement(aim.normalize().scale(SPEED));
		needsSync = true;
		entityData.set(FLYING, true);
		playSound(SoundEvents.TRIDENT_THROW.value(), 1.0F, 1.6F);
	}

	private void vanish(ServerLevel level) {
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getY(), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
		playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6F, 1.4F);
		discard();
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof SiftCreature);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}
}
