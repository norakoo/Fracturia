package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.dimension.sift.soul.SoulEvents;
import com.norako.fracturia.dimension.sift.spawn.MonarchReign;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le Monarch : le dernier Sculker, et le boss ultime du Sift. Il tombe du ciel sur son nid, ses coups lui rendent la vie qu'ils prennent,
 * et il se bat avec son reflet dès qu'il a perdu un quart de la sienne.
 */
public final class Monarch extends MonarchBody {
	public static final double MAX_HEALTH = 500.0;
	private static final int SOULS = 50;
	private static final int EXPERIENCE = 500;

	/** Arrivée, en ticks : il devient visible, s'écrase, puis ouvre ses plumes. */
	public static final int FALL = 18;
	public static final int IMPACT = 23;
	private static final int OPENING = 44;
	private static final double IMPACT_RADIUS = 3.5;
	private static final float IMPACT_DAMAGE = 10.0F;

	private static final int SCREAM = 19;
	private static final int FIRST_SUMMON = 200;
	/** Temps de répit après la mort du dernier Sculker appelé, avant qu'il puisse en appeler d'autres : une minute. */
	private static final int SUMMON_REST = 1200;
	private static final int SUMMON_CHECK = 10;

	/** Le reflet se détache à ce tick de l'action. */
	private static final int SEPARATION = 20;
	private static final float ECHO_HEALTH = 0.75F;
	private static final int ECHO_RETURN = 600;

	private static final int BURST = 67;

	/** Il ne poursuit personne plus loin que ça de son nid. */
	private static final int NEST_RADIUS = 38;
	private static final double HOME_DISTANCE = 6.0;
	private static final double WALK_HOME = 0.74;

	private static final double ALONE_RANGE = 64.0;
	private static final int ALONE_TICKS = 200;
	private static final double DESPAWN_DISTANCE = 112.0;

	/** Le milieu de son nid, ou rien s'il est tombé ailleurs. */
	private @Nullable BlockPos nest;
	private @Nullable MonarchEcho echo;
	/** Vrai dès qu'il a perdu un quart de sa vie, même s'il s'est soigné depuis. */
	private boolean wounded;
	private int nextEcho;
	private int nextSummon = FIRST_SUMMON;
	private int aloneTicks;

	public Monarch(EntityType<? extends Monarch> type, Level level) {
		super(type, level, MonarchBossBar.MONARCH);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return attributes(MAX_HEALTH);
	}

	/** Toute façon de le faire apparaître commence par sa chute. */
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		face(getYRot());
		begin(MonarchAction.SPAWN);
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	/** Il reste dans ce nid jusqu'à sa mort. */
	public void settle(BlockPos center) {
		nest = center;
		setHomeTo(center, NEST_RADIUS);
		setPersistenceRequired();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("nest", BlockPos.CODEC, nest);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		input.read("nest", BlockPos.CODEC).ifPresent(this::settle);
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return distanceSquared > DESPAWN_DISTANCE * DESPAWN_DISTANCE;
	}

	@Override
	float power() {
		return 1.0F;
	}

	@Override
	MonarchBody healed() {
		return this;
	}

	@Override
	@Nullable MonarchBody partner() {
		return hasEcho() ? echo : null;
	}

	/** Son reflet passe avant ses attaques. */
	@Override
	boolean hasOtherPlans() {
		return wounded && !hasEcho() && tickCount >= nextEcho;
	}

	private boolean hasEcho() {
		return echo != null && echo.isAlive();
	}

	// ---- À chaque tick

	@Override
	protected void tickServer(ServerLevel level) {
		forgetFarTarget();
		wounded |= getHealth() <= getMaxHealth() * ECHO_HEALTH;
		if (level.getNearestPlayer(getX(), getY(), getZ(), ALONE_RANGE, false) != null) {
			aloneTicks = 0;
		} else if (++aloneTicks == ALONE_TICKS) {
			// Plus personne : le prochain combat repart de zéro
			setHealth(getMaxHealth());
			banishEcho();
			wounded = false;
			nextEcho = 0;
		}
		if (tickCount % SUMMON_CHECK == 0 && !MonarchSummons.canCall(this)) {
			nextSummon = tickCount + SUMMON_REST;
		}
		if (action() != MonarchAction.NONE || !onGround()) {
			return;
		}
		LivingEntity target = getTarget();
		if (target == null) {
			walkHome();
		} else if (hasOtherPlans()) {
			begin(MonarchAction.ECHO);
			playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 4.0F, 0.6F);
		} else if (tickCount >= nextSummon && MonarchSummons.canCall(this)) {
			nextSummon = tickCount + SUMMON_REST;
			begin(MonarchAction.SUMMON);
		}
	}

	private void forgetFarTarget() {
		LivingEntity target = getTarget();
		if (nest != null && target != null && !isWithinHome(target.blockPosition())) {
			setTarget(null);
		}
	}

	private void walkHome() {
		if (nest != null && getNavigation().isDone() && !nest.closerToCenterThan(position(), HOME_DISTANCE)) {
			getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, WALK_HOME);
		}
	}

	private void banishEcho() {
		if (echo != null) {
			echo.discard();
			echo = null;
		}
	}

	/** Son reflet vient d'être vaincu : un autre viendra plus tard. */
	void echoFell() {
		nextEcho = tickCount + ECHO_RETURN;
	}

	// ---- Arrivée, cri et reflet

	/** Il est encore trop haut pour qu'on le voie. */
	private boolean isInSky() {
		return action() == MonarchAction.SPAWN && actionTicks() < FALL;
	}

	@Override
	protected boolean isUntouchable() {
		return action() == MonarchAction.SPAWN;
	}

	@Override
	public boolean isPickable() {
		return super.isPickable() && !isInSky();
	}

	@Override
	protected boolean showsBar() {
		return action() != MonarchAction.SPAWN || actionTicks() >= IMPACT;
	}

	@Override
	protected void tickAction(ServerLevel level, MonarchAction action) {
		super.tickAction(level, action);
		int tick = actionTicks();
		switch (action) {
			case SPAWN -> tickArrival(level, tick);
			case SUMMON -> {
				if (tick == SCREAM) {
					playSound(SoundEvents.WARDEN_ROAR, 5.0F, 1.3F);
				}
				MonarchSummons.tick(level, this, tick - SCREAM);
			}
			case ECHO -> {
				if (tick == SEPARATION) {
					playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 5.0F, 0.6F);
					echo = MonarchEcho.tearFrom(level, this);
				}
			}
			default -> {
			}
		}
	}

	private void tickArrival(ServerLevel level, int tick) {
		if (tick == 2) {
			playSound(SoundEvents.TRIDENT_THUNDER.value(), 4.0F, 1.4F);
		} else if (tick == IMPACT) {
			crash(level);
		} else if (tick == OPENING) {
			playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.4F);
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 5.0F, 0.6F);
		}
	}

	private void crash(ServerLevel level) {
		playSound(SoundEvents.GENERIC_EXPLODE.value(), 5.0F, 0.6F);
		playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 5.0F, 0.5F);
		BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn());
		level.sendParticles(debris, getX(), getY() + 0.3, getZ(), 160, 2.2, 0.4, 2.2, 0.4);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 24, 1.6, 0.2, 1.6, 0.03);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(IMPACT_RADIUS, 0.0, IMPACT_RADIUS), MonarchAttacks::canHurt)) {
			Vec3 away = position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0);
			if (away.horizontalDistance() <= IMPACT_RADIUS && victim.hurtServer(level, damageSources().mobAttack(this), IMPACT_DAMAGE)) {
				away = away.normalize();
				victim.setDeltaMovement(away.x * 1.4, 0.6, away.z * 1.4);
				victim.syncVelocity = true;
			}
		}
	}

	// ---- Mort

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (isDeadOrDying() && level() instanceof ServerLevel level) {
			MonarchReign.get(level).fall(nest);
			if (hasEcho()) {
				echo.fade();
			}
		}
	}

	@Override
	protected void tickDying(ServerLevel level, int ticks) {
		if (ticks == BURST) {
			playSound(SoundEvents.WARDEN_SONIC_BOOM, 5.0F, 0.6F);
			playSound(SoundEvents.TOTEM_USE, 3.0F, 0.6F);
			Vec3 heart = position().add(0.0, 3.0, 0.0);
			level.sendParticles(ParticleTypes.SCULK_SOUL, heart.x, heart.y, heart.z, 60, 1.0, 1.2, 1.0, 0.12);
			level.sendParticles(ParticleTypes.END_ROD, heart.x, heart.y, heart.z, 50, 0.6, 0.8, 0.6, 0.18);
			ExperienceOrb.award(level, heart, EXPERIENCE);
			SoulEvents.release(level, this, SOULS);
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide() && reason != RemovalReason.KILLED) {
			banishEcho();
		}
		super.remove(reason);
	}

	/** Il ignore les joueurs qui restent loin de son nid. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return super.canAttack(target) && (nest == null || !(target instanceof Player) || isWithinHome(target.blockPosition()));
	}
}
