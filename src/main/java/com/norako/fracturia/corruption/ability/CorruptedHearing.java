package com.norako.fracturia.corruption.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import org.jspecify.annotations.Nullable;

/**
 * Ouïe d'une créature corrompue, avec les vibrations du Warden : la laine les bloque et un joueur accroupi
 * n'en fait pas. Un joueur entendu devient la cible, même derrière un mur ; un projectile qui tombe
 * attire seulement la créature à son point de chute. Un joueur silencieux et hors de vue finit par être oublié.
 */
public final class CorruptedHearing implements VibrationSystem, VibrationSystem.User {
	private static final int RADIUS = 16;
	/** Temps minimal entre deux vibrations entendues. */
	private static final int COOLDOWN = 40;
	/** Un joueur silencieux et hors de vue est oublié après ce temps. */
	private static final int MEMORY = 200;

	private final Mob mob;
	private final PositionSource position;
	private final VibrationSystem.Data data = new VibrationSystem.Data();
	private final DynamicGameEventListener<VibrationSystem.Listener> listener;
	private @Nullable LivingEntity heard;
	private int cooldown;
	private int memory;

	public CorruptedHearing(Mob mob) {
		this.mob = mob;
		this.position = new EntityPositionSource(mob, mob.getEyeHeight());
		this.listener = new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
	}

	public DynamicGameEventListener<VibrationSystem.Listener> listener() {
		return listener;
	}

	/** Appelé à chaque tick côté serveur. */
	public void tick(ServerLevel level) {
		if (cooldown > 0) {
			cooldown--;
		}
		VibrationSystem.Ticker.tick(level, data, this);
		if (mob.getTarget() instanceof Player player && player != heard) {
			remember(player);
		}
		if (heard == null) {
			return;
		}
		if (mob.getSensing().hasLineOfSight(heard)) {
			memory = MEMORY;
		} else if (--memory <= 0) {
			if (mob.getTargetUnchecked() == heard) {
				mob.setTarget(null);
			}
			heard = null;
		}
	}

	/** Le breeze choisit sa cible avec son cerveau et n'en accepte aucune qu'il ne voit pas : il va voir d'où vient le bruit. */
	private boolean targetsWithBrain() {
		return mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED);
	}

	private void investigate(BlockPos pos) {
		if (targetsWithBrain()) {
			mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 0.6f, 1));
		} else {
			mob.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
		}
	}

	private void remember(LivingEntity target) {
		heard = target;
		memory = MEMORY;
	}

	@Override
	public VibrationSystem.Data getVibrationData() {
		return data;
	}

	@Override
	public VibrationSystem.User getVibrationUser() {
		return this;
	}

	@Override
	public int getListenerRadius() {
		return RADIUS;
	}

	@Override
	public PositionSource getPositionSource() {
		return position;
	}

	@Override
	public TagKey<GameEvent> getListenableEvents() {
		return GameEventTags.WARDEN_CAN_LISTEN;
	}

	@Override
	public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
		if (cooldown > 0 || mob.isNoAi() || mob.isDeadOrDying()) {
			return false;
		}
		LivingEntity target = mob.getTarget();
		return (target == null || target == heard) && playerBehind(context.sourceEntity()) != null;
	}

	@Override
	public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event,
			@Nullable Entity source, @Nullable Entity projectileOwner, float distance) {
		if (mob.isDeadOrDying()) {
			return;
		}
		cooldown = COOLDOWN;
		LivingEntity target = mob.getTarget();
		if (target == null) {
			mob.playSound(SoundEvents.WARDEN_TENDRIL_CLICKS, 1.0f, mob.getVoicePitch());
		}
		if (source instanceof Player player && mob.canAttack(player) && !targetsWithBrain()) {
			if (target == null || target == player) {
				mob.setTarget(player);
				remember(player);
			}
		} else if (target == null) {
			investigate(pos);
		}
	}

	/** Le joueur attaquable à l'origine du bruit, directement ou par son projectile. */
	private @Nullable Player playerBehind(@Nullable Entity source) {
		Entity origin = source instanceof TraceableEntity traceable && !(source instanceof LivingEntity)
			? traceable.getOwner() : source;
		return origin instanceof Player player && mob.canAttack(player) ? player : null;
	}
}
