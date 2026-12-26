package com.norako.fracturia.dimension.sift.knockdown;

import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Un joueur projeté au sol. Il vole, s'écrase, reste étourdi par terre, puis se relève. Pendant tout ce temps,
 * il ne peut ni bouger, ni frapper, ni regarder autour de lui. Le serveur n'envoie que l'instant du choc :
 * chaque joueur en déduit la suite.
 */
public final class Knockdown {
	/** Il touche le sol, il commence à se relever, il est debout : en ticks depuis le choc. */
	public static final int LANDING = 17;
	public static final int RISING = 58;
	public static final int END = 74;

	/** Il est debout. */
	public static final float STANDING = -1.0F;

	/** Hauteur de l'envol. Il retombe de moins de 3 blocs : la chute ne le blesse pas. */
	private static final double LIFT = 0.72;

	private Knockdown() {
	}

	/** @param way direction où il part, de longueur 1 ; @param push sa vitesse, en blocs par tick */
	public static void knock(ServerPlayer player, Vec3 way, double push) {
		player.stopUsingItem();
		player.stopFallFlying();
		player.stopRiding();
		player.setSprinting(false);
		player.resetFallDistance();
		player.setDeltaMovement(way.x * push, LIFT, way.z * push);
		player.syncVelocity = true;
		player.setAttached(FracturiaAttachments.KNOCKED_DOWN_AT, player.level().getGameTime());
	}

	/** Temps écoulé depuis le choc, en ticks, ou STANDING. */
	public static float ticks(Player player, float partialTick) {
		Long since = player.getAttached(FracturiaAttachments.KNOCKED_DOWN_AT);
		if (since == null || !player.isAlive()) {
			return STANDING;
		}
		float ticks = player.level().getGameTime() - since + partialTick;
		return ticks < END ? Math.max(0.0F, ticks) : STANDING;
	}

	public static boolean isDown(Player player) {
		return ticks(player, 0.0F) != STANDING;
	}
}
