package com.norako.fracturia.dimension.end.entity.enderman;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Ce que l'Enderman fait côté serveur : sa colère, ses coups qui blessent à l'impact, et le bloc qu'il arrache. */
public final class EndermanCombat {
	/** La griffe touche 0,25 seconde après le départ du coup. */
	private static final int IMPACT = 5;
	/** Au-delà de cette distance entre les deux corps, le coup est esquivé. */
	private static final double REACH = 1.4;
	private static final int SCREAM = 35;
	/** Il ne refait pas sa crise à chaque fois qu'il change de cible. */
	private static final int RAGE_COOLDOWN = 400;
	/** Il est debout avec le bloc. */
	private static final int TAKEN = 32;
	private static final double GRAB_MIN = 0.9;
	private static final double GRAB_MAX = 2.4;

	private final Enderman enderman;
	private @Nullable LivingEntity lastTarget;
	private @Nullable Entity victim;
	private boolean leftHanded;
	private long nextRage;

	public EndermanCombat(Enderman enderman) {
		this.enderman = enderman;
	}

	/** Le coup lui-même, avec les dégâts du jeu. */
	public interface Strike {
		void hit(ServerLevel level, Entity victim);
	}

	public void tick(ServerLevel level, Strike strike) {
		LivingEntity target = enderman.getTarget();
		if (target != null && lastTarget == null) {
			rage(level, target);
		}
		lastTarget = target;

		EndermanAction action = EndermanAction.of(enderman);
		if (action == null) {
			return;
		}
		int elapsed = action.elapsed(enderman);
		if (elapsed >= action.move().duration() || elapsed < 0 || !enderman.isAlive()) {
			EndermanAction.end(enderman);
			return;
		}
		switch (action.move()) {
			case RAGE -> {
				if (elapsed == SCREAM) {
					enderman.playSound(SoundEvents.ENDERMAN_SCREAM, 3.0F, 0.6F);
				}
			}
			case CLAW_RIGHT, CLAW_LEFT -> {
				if (elapsed == IMPACT && victim != null) {
					if (canReach(victim)) {
						strike.hit(level, victim);
					}
					victim = null;
				}
			}
			case GRAB -> {
				if (elapsed == TAKEN) {
					action.block().ifPresent(pos -> take(level, pos));
				}
			}
		}
	}

	/** Seulement si on l'a provoqué du regard : frappé, il se défend tout de suite. */
	private void rage(ServerLevel level, LivingEntity target) {
		if (level.getGameTime() < nextRage || enderman.hurtTime > 0 || enderman.isPassenger()) {
			return;
		}
		nextRage = level.getGameTime() + RAGE_COOLDOWN;
		enderman.getNavigation().stop();
		face(enderman, target.position());
		EndermanAction.begin(enderman, EndermanMove.RAGE, null);
	}

	/** Commence un coup de griffe, d'un bras puis de l'autre. */
	public boolean attack(Entity target) {
		EndermanAction action = EndermanAction.of(enderman);
		if (action != null && (action.move().isClaw() || EndermanAction.isHelpless(enderman))) {
			return false;
		}
		victim = target;
		EndermanAction.begin(enderman, leftHanded ? EndermanMove.CLAW_LEFT : EndermanMove.CLAW_RIGHT, null);
		leftHanded = !leftHanded;
		return true;
	}

	/** Un coup reçu le sort de sa colère ou de sa contemplation. */
	public void onHurt(ServerLevel level) {
		nextRage = Math.max(nextRage, level.getGameTime() + 100);
		if (EndermanAction.isHelpless(enderman)) {
			EndermanAction.end(enderman);
		}
	}

	private boolean canReach(Entity target) {
		return target.isAlive() && target.level() == enderman.level()
			&& enderman.getBoundingBox().inflate(REACH, 0.5, REACH).intersects(target.getBoundingBox()) && enderman.hasLineOfSight(target);
	}

	/** Le jeu a choisi un bloc : s'il est bien placé, il se tourne vers lui et se baisse. */
	public static void grab(Enderman enderman, BlockPos pos) {
		double distance = Vec3.atCenterOf(pos).subtract(enderman.position()).horizontalDistance();
		if (pos.getY() != enderman.getBlockY() || distance < GRAB_MIN || distance > GRAB_MAX || !enderman.onGround()
				|| enderman.getTarget() != null || EndermanAction.of(enderman) != null) {
			return;
		}
		enderman.getNavigation().stop();
		face(enderman, Vec3.atCenterOf(pos));
		EndermanAction.begin(enderman, EndermanMove.GRAB, pos);
	}

	private void take(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.ENDERMAN_HOLDABLE) && enderman.getCarriedBlock() == null && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			level.removeBlock(pos, false);
			level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(enderman, state));
			enderman.setCarriedBlock(state.getBlock().defaultBlockState());
		}
	}

	private static void face(Enderman enderman, Vec3 at) {
		float rot = (float) (Mth.atan2(at.z - enderman.getZ(), at.x - enderman.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		enderman.setYRot(rot);
		enderman.setYBodyRot(rot);
		enderman.setYHeadRot(rot);
	}
}
