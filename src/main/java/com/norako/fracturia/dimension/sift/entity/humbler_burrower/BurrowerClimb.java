package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sous terre, un Humbler Burrower monte et descend les parois en nageant dedans, à la verticale. Côté serveur. */
public final class BurrowerClimb {
	/** Dans quel sens il longe une paroi. */
	public enum Way {
		NONE, UP, DOWN
	}

	/** Ce qui l'attend devant lui. */
	enum Path {
		OPEN, CLIMBING, BLOCKED
	}

	/** Pour tourner autour de sa cible, il se contente de petites parois. Pour la rejoindre, il en franchit de grandes. */
	private static final int LOW = 3;
	private static final int HIGH = 16;
	/** Une différence d'un seul bloc est une marche : il la passe sans quitter le sol. */
	private static final double STEP = 1.05;
	private static final int CLIFF = 2;

	private static final double SPEED = 0.36;
	/** Ce que la gravité lui enlève à chaque tick. */
	private static final double GRAVITY = 0.08;
	private static final double CLING = 0.2;
	private static final double REACH = 0.9;
	private static final int MAX_TICKS = 70;

	private final HumblerBurrower burrower;
	/** Où pointe son ventre quand il monte, et son dos quand il descend : toujours là où il regardait en arrivant. */
	private Direction forward = Direction.NORTH;
	private boolean wasOnGround;
	private int ticks;

	BurrowerClimb(HumblerBurrower burrower) {
		this.burrower = burrower;
	}

	Direction forward() {
		return forward;
	}

	/** Regarde devant lui et, s'il le faut, s'engage dans la paroi. @param far s'il est prêt à franchir une grande paroi */
	Path look(Vec3 way, double speed, boolean far) {
		int limit = far ? HIGH : LOW;
		boolean leftGround = wasOnGround && !burrower.onGround();
		wasOnGround = burrower.onGround();
		if (leftGround) {
			return depth(box()) >= CLIFF && startDown(way) ? Path.CLIMBING : Path.OPEN;
		}
		if (!burrower.onGround()) {
			return Path.OPEN;
		}
		Direction wall = wall(way, speed);
		if (wall != null) {
			if (height(wall) > limit) {
				return Path.BLOCKED;
			}
			start(Way.UP, wall);
			return Path.CLIMBING;
		}
		return depth(box().move(way.scale(speed + REACH))) > limit ? Path.BLOCKED : Path.OPEN;
	}

	/** À chaque tick passé dans la paroi. */
	void tick() {
		Vec3 ahead = forward.getUnitVec3();
		boolean up = burrower.climbing() == Way.UP;
		boolean held = hits(box().move(ahead.scale(up ? REACH : -REACH)));
		boolean stopped = up ? hits(box().move(0.0, SPEED, 0.0)) : burrower.onGround();
		if (!held || stopped || ++ticks > MAX_TICKS) {
			stop();
			// Arrivé en haut, il passe le bord
			burrower.setDeltaMovement(ahead.scale(SPEED).add(0.0, up && !held ? GRAVITY : 0.0, 0.0));
			return;
		}
		burrower.setDeltaMovement(ahead.scale(up ? CLING : -CLING).add(0.0, up ? SPEED : -SPEED, 0.0));
	}

	void stop() {
		burrower.climb(Way.NONE);
		wasOnGround = false;
	}

	private void start(Way way, Direction forward) {
		this.forward = forward;
		ticks = 0;
		burrower.climb(way);
		tick();
	}

	/** Il vient de passer un bord : il se plaque contre la paroi qu'il a sous lui. */
	private boolean startDown(Vec3 way) {
		for (Direction side : sides(way)) {
			if (hits(box().move(side.getUnitVec3().scale(-REACH)).move(0.0, -0.5, 0.0))) {
				start(Way.DOWN, side);
				return true;
			}
		}
		return false;
	}

	/** La paroi qui lui barre la route, ou null. */
	private Direction wall(Vec3 way, double speed) {
		for (Direction side : sides(way)) {
			double toward = way.dot(side.getUnitVec3());
			if (toward > 0.35 && hits(box().move(side.getUnitVec3().scale(speed * toward + 0.1)).move(0.0, STEP, 0.0))) {
				return side;
			}
		}
		return null;
	}

	/** Nombre de blocs à monter pour passer au-dessus, ou plus que HIGH s'il n'y a pas la place. */
	private int height(Direction wall) {
		AABB over = box().move(wall.getUnitVec3().scale(REACH));
		for (int height = 1; height <= HIGH; height++) {
			if (hits(box().move(0.0, height, 0.0))) {
				break;
			}
			if (!hits(over.move(0.0, height, 0.0))) {
				return height;
			}
		}
		return HIGH + 1;
	}

	/** Nombre de blocs vides sous cette boîte, ou plus que HIGH au-dessus du vide. */
	private int depth(AABB box) {
		int depth = 0;
		while (depth <= HIGH && !hits(box.move(0.0, -depth - 0.2, 0.0))) {
			depth++;
		}
		return depth;
	}

	/** Les deux côtés vers lesquels il va, le plus direct d'abord. */
	private static Direction[] sides(Vec3 way) {
		Direction x = way.x > 0.0 ? Direction.EAST : Direction.WEST;
		Direction z = way.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
		return Math.abs(way.x) > Math.abs(way.z) ? new Direction[]{x, z} : new Direction[]{z, x};
	}

	private AABB box() {
		return burrower.getBoundingBox();
	}

	private boolean hits(AABB box) {
		return !burrower.level().noCollision(burrower, box.deflate(1.0E-3));
	}
}
