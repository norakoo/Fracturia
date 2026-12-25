package com.norako.fracturia.dimension.sift.entity.harmonizer;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * L'attraction de l'orbe. Chaque joueur calcule la sienne chez lui, pour qu'elle reste fluide :
 * au sol elle est plus forte que la marche, mais chaque saut le rejette loin d'elle.
 */
final class HarmonizerVortex {
	static final double RANGE = 10.0;
	private static final int START = 22;
	private static final int END = 86;

	/** Vitesse gagnée à chaque tick vers l'orbe, au sol puis en l'air. */
	private static final double GROUND_PULL = 0.13;
	private static final double AIR_PULL = 0.006;
	private static final double JUMP_PUSH = 0.32;
	/** Tout près de l'orbe, elle ne tire plus. */
	private static final double CENTER = 0.8;

	private final Harmonizer harmonizer;
	private boolean wasOnGround;

	HarmonizerVortex(Harmonizer harmonizer) {
		this.harmonizer = harmonizer;
	}

	static boolean isPulling(int time) {
		return time >= START && time <= END;
	}

	void tick(int time) {
		if (!isPulling(time)) {
			return;
		}
		for (Player player : harmonizer.level().players()) {
			if (player.isLocalPlayer()) {
				pull(player);
			}
		}
	}

	private void pull(Player player) {
		boolean jumped = wasOnGround && !player.onGround() && player.getDeltaMovement().y > 0.0;
		wasOnGround = player.onGround();
		Vec3 way = harmonizer.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
		double distance = way.length();
		if (player.isCreative() || player.isSpectator() || player.isPassenger() || distance > RANGE || Math.abs(harmonizer.getY() - player.getY()) > RANGE) {
			return;
		}
		Vec3 toOrb = distance > 0.01 ? way.scale(1.0 / distance) : Vec3.ZERO;
		if (jumped) {
			player.addDeltaMovement(toOrb.scale(-JUMP_PUSH));
		} else if (distance > CENTER) {
			player.addDeltaMovement(toOrb.scale(player.onGround() ? GROUND_PULL : AIR_PULL));
		}
	}
}
