package com.norako.fracturia.dimension.sift.entity.trapper;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Un pilier magique du Trapper. Il barre le passage, on peut le casser ; sinon il explose. */
public final class MagicPillar extends Entity {
	public enum State {STANDING, BROKEN, EXPLODED}

	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(MagicPillar.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(MagicPillar.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(MagicPillar.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(MagicPillar.class, EntityDataSerializers.FLOAT);

	/** Assez large pour que personne ne passe entre deux piliers voisins. */
	public static final float WIDTH = 1.4F;
	public static final float HEIGHT = 2.0F;
	private static final float HEALTH = 6.0F;
	/** Il devient solide une fois bien sorti du sol, en ticks. */
	private static final int RISE = 3;
	/** Temps que ses éclats mettent à disparaître. */
	private static final int REMAINS = 16;
	private static final byte STRUCK = 60;

	private @Nullable PillarCircle circle;
	private float health = HEALTH;
	/** Depuis quand il n'est plus debout, et depuis son dernier coup reçu, en ticks. */
	private int endedAt;
	private int struckAt = -100;

	public MagicPillar(EntityType<? extends MagicPillar> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/**
	 * @param angle sa place sur le cercle, en radians
	 * @param delay temps avant qu'il sorte du sol, en ticks
	 * @param fuse  temps avant qu'il explose
	 */
	MagicPillar(ServerLevel level, PillarCircle circle, Vec3 at, float angle, int delay, int fuse) {
		this(FracturiaEntities.MAGIC_PILLAR, level);
		this.circle = circle;
		setPos(at);
		entityData.set(ANGLE, angle);
		entityData.set(DELAY, delay);
		entityData.set(FUSE, fuse);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		entityData.define(STATE, State.STANDING.ordinal());
		entityData.define(DELAY, 0);
		entityData.define(FUSE, 60);
		entityData.define(ANGLE, 0.0F);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (STATE.equals(accessor)) {
			endedAt = tickCount;
		}
	}

	public State state() {
		return State.values()[entityData.get(STATE)];
	}

	public float angle() {
		return entityData.get(ANGLE);
	}

	/** Temps depuis qu'il sort du sol, en ticks. Négatif s'il attend encore. */
	public float age(float partialTick) {
		return tickCount + partialTick - entityData.get(DELAY);
	}

	/** Temps qu'il lui reste avant d'exploser, en ticks. */
	public float timeLeft(float partialTick) {
		return entityData.get(FUSE) - tickCount - partialTick;
	}

	public float sinceEnd(float partialTick) {
		return tickCount + partialTick - endedAt;
	}

	public float sinceStruck(float partialTick) {
		return tickCount + partialTick - struckAt;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (state() != State.STANDING) {
			if (sinceEnd(0.0F) >= REMAINS) {
				discard();
			}
		} else if (circle == null || circle.isAbandoned()) {
			end(State.BROKEN);
		} else if (timeLeft(0.0F) <= 0.0F) {
			end(State.EXPLODED);
			circle.explode(level, this);
		} else if (age(0.0F) == 0.0F) {
			playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, 0.6F + random.nextFloat() * 0.3F);
		}
	}

	private void end(State state) {
		entityData.set(STATE, state.ordinal());
		if (state == State.EXPLODED) {
			playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.3F + random.nextFloat() * 0.3F);
		}
		playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5F, 0.7F + random.nextFloat() * 0.3F);
	}

	private boolean isStanding() {
		return state() == State.STANDING && age(0.0F) >= RISE;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (!isStanding() || source.getEntity() instanceof SiftCreature) {
			return false;
		}
		health -= damage;
		if (health <= 0.0F) {
			end(State.BROKEN);
		} else {
			level.broadcastEntityEvent(this, STRUCK);
			playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1.5F, 0.8F);
		}
		return true;
	}

	@Override
	public void handleEntityEvent(byte event) {
		if (event == STRUCK) {
			struckAt = tickCount;
		} else {
			super.handleEntityEvent(event);
		}
	}

	/** Les créatures du Sift le traversent, pour ne pas rester coincées dans leurs propres pièges. */
	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return isStanding() && !(other instanceof SiftCreature);
	}

	@Override
	public boolean isPickable() {
		return isStanding();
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
