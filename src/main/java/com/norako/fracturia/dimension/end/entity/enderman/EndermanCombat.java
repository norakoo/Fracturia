package com.norako.fracturia.dimension.end.entity.enderman;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Ce que l'Enderman fait côté serveur : sa colère, ses coups qui blessent à l'impact, et le bloc qu'il arrache puis repose. */
public final class EndermanCombat {
	/** La griffe touche 0,25 seconde après le départ du coup. */
	private static final int IMPACT = 5;
	/** Au-delà de cette distance entre les deux corps, le coup est esquivé. */
	private static final double REACH = 1.4;
	/** Il ne refait pas sa crise à chaque fois qu'il change de cible. */
	private static final int RAGE_COOLDOWN = 400;
	/** Il est encore baissé, juste avant de se relever avec le bloc. */
	private static final int TAKEN = 26;
	/** Il vient de se baisser : le bloc touche le sol. */
	private static final int TOUCHED = 10;
	/** Il est encore baissé, et lâche le bloc. */
	private static final int PLACED = 19;
	/** Le bloc quitte ses mains un peu après être apparu au sol, pour ne jamais disparaître entre les deux. */
	private static final int RELEASED = 22;
	private static final double GRAB_MIN = 0.9;
	private static final double GRAB_MAX = 2.4;
	/** Distance entre lui et le centre du bloc, quand il se téléporte juste en face. */
	private static final double GRAB_SPOT = 1.3125;

	private final Enderman enderman;
	private @Nullable LivingEntity lastTarget;
	private @Nullable Entity victim;
	private boolean leftHanded;
	private long nextRage;
	private long hurtAt = -100;
	/** Son bloc est déjà au sol, mais encore dessiné dans ses mains. */
	private boolean placed;

	public EndermanCombat(Enderman enderman) {
		this.enderman = enderman;
	}

	/** Le coup lui-même, avec les dégâts du jeu. */
	public interface Strike {
		void hit(ServerLevel level, Entity victim);
	}

	public void tick(ServerLevel level, Strike strike) {
		if (placed && (EndermanAction.of(enderman) == null || EndermanAction.of(enderman).elapsed(enderman) >= RELEASED)) {
			letGo();
		}
		LivingEntity target = enderman.getTarget();
		if (target != null && lastTarget == null) {
			rage(level, target);
		}
		lastTarget = target;
		EndermanSounds.tick(enderman, level.getGameTime() - hurtAt);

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
			}
			case CLAW_RIGHT, CLAW_LEFT -> {
				if (elapsed == IMPACT && victim != null) {
					if (canReach(victim)) {
						strike.hit(level, victim);
						EndermanSounds.strike(enderman);
					}
					victim = null;
				}
			}
			case GRAB -> {
				if (elapsed == TAKEN) {
					action.block().ifPresent(pos -> take(level, pos));
				}
			}
			case PLACE -> {
				if (elapsed == TOUCHED && enderman.getCarriedBlock() != null) {
					EndermanSounds.setDown(enderman, enderman.getCarriedBlock());
				}
				if (elapsed == PLACED) {
					action.block().ifPresent(pos -> putDown(level, pos));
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

	/** Il ne garde rien d'un bloc déjà posé. À appeler avant tout dégât, sinon il le laisserait tomber en double. */
	public void letGo() {
		if (placed) {
			placed = false;
			enderman.setCarriedBlock(null);
		}
	}

	/** Un coup reçu le sort de sa colère ou de sa contemplation. */
	public void onHurt(ServerLevel level) {
		hurtAt = level.getGameTime();
		nextRage = Math.max(nextRage, hurtAt + 100);
		if (EndermanAction.isHelpless(enderman)) {
			EndermanAction.end(enderman);
		}
	}

	private boolean canReach(Entity target) {
		return target.isAlive() && target.level() == enderman.level()
			&& enderman.getBoundingBox().inflate(REACH, 0.5, REACH).intersects(target.getBoundingBox()) && enderman.hasLineOfSight(target);
	}

	/** Le jeu a choisi un bloc : s'il est bien placé, il se téléporte juste en face et se baisse. */
	public static void grab(Enderman enderman, BlockPos pos) {
		double distance = Vec3.atCenterOf(pos).subtract(enderman.position()).horizontalDistance();
		if (pos.getY() != enderman.getBlockY() || distance < GRAB_MIN || distance > GRAB_MAX || !enderman.onGround()
				|| enderman.getTarget() != null || EndermanAction.of(enderman) != null) {
			return;
		}
		enderman.getNavigation().stop();
		Vec3 spot = spotFacing(enderman, pos);
		if (spot != null) {
			enderman.setPos(spot);
			enderman.setDeltaMovement(Vec3.ZERO);
		}
		face(enderman, Vec3.atCenterOf(pos));
		EndermanAction.begin(enderman, EndermanMove.GRAB, pos, spot);
	}

	/** Le côté libre du bloc le plus proche de lui, ou {@code null} : il se tourne alors simplement vers le bloc. */
	private static @Nullable Vec3 spotFacing(Enderman enderman, BlockPos pos) {
		Vec3 nearest = null;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			Vec3 spot = Vec3.atBottomCenterOf(pos).add(side.getStepX() * GRAB_SPOT, enderman.getY() - pos.getY(), side.getStepZ() * GRAB_SPOT);
			AABB body = enderman.getBoundingBox().move(spot.subtract(enderman.position()));
			boolean free = enderman.level().noCollision(enderman, body) && !enderman.level().noCollision(enderman, body.move(0, -0.1, 0));
			if (free && (nearest == null || spot.distanceToSqr(enderman.position()) < nearest.distanceToSqr(enderman.position()))) {
				nearest = spot;
			}
		}
		return nearest;
	}

	/** Le jeu veut qu'il pose son bloc : il choisit une place libre autour de ses pieds, se tourne vers elle et se baisse. */
	public static void place(ServerLevel level, Enderman enderman) {
		BlockState carried = enderman.getCarriedBlock();
		if (carried == null || !enderman.onGround() || enderman.getTarget() != null || EndermanAction.of(enderman) != null) {
			return;
		}
		List<BlockPos> free = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(enderman.blockPosition().offset(-1, 0, -1), enderman.blockPosition().offset(1, 0, 1))) {
			if (Vec3.atCenterOf(pos).subtract(enderman.position()).horizontalDistance() >= GRAB_MIN && canPlace(level, pos, Block.updateFromNeighbourShapes(carried, level, pos))) {
				free.add(pos.immutable());
			}
		}
		if (!free.isEmpty()) {
			BlockPos pos = free.get(enderman.getRandom().nextInt(free.size()));
			enderman.getNavigation().stop();
			face(enderman, Vec3.atCenterOf(pos));
			EndermanAction.begin(enderman, EndermanMove.PLACE, pos);
		}
	}

	/** Les conditions du jeu, et personne à cet endroit, pas même lui. */
	private static boolean canPlace(ServerLevel level, BlockPos pos, BlockState state) {
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		return level.getBlockState(pos).isAir() && !ground.isAir() && !ground.is(Blocks.BEDROCK) && ground.isCollisionShapeFullBlock(level, below)
			&& state.canSurvive(level, pos) && level.getEntities(null, new AABB(pos)).isEmpty();
	}

	/** Si la place vient d'être prise, il garde son bloc. */
	private void putDown(ServerLevel level, BlockPos pos) {
		BlockState carried = enderman.getCarriedBlock();
		if (carried == null || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return;
		}
		BlockState state = Block.updateFromNeighbourShapes(carried, level, pos);
		if (canPlace(level, pos, state)) {
			level.setBlockAndUpdate(pos, state);
			level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(enderman, state));
			placed = true;
		}
	}

	private void take(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.ENDERMAN_HOLDABLE) && enderman.getCarriedBlock() == null && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			level.removeBlock(pos, false);
			level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(enderman, state));
			enderman.setCarriedBlock(state.getBlock().defaultBlockState());
			EndermanSounds.tearOut(enderman, state);
		}
	}

	private static void face(Enderman enderman, Vec3 at) {
		float rot = (float) (Mth.atan2(at.z - enderman.getZ(), at.x - enderman.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		enderman.setYRot(rot);
		enderman.setYBodyRot(rot);
		enderman.setYHeadRot(rot);
	}
}
