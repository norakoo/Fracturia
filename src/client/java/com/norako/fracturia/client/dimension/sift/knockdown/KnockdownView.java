package com.norako.fracturia.client.dimension.sift.knockdown;

import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.Comparator;

/**
 * Ce que voit un joueur projeté au sol : il part à la renverse, sa tête cogne la terre et rebondit, il reste couché sur le
 * côté, puis se relève en poussant sur ses bras.
 */
public final class KnockdownView {
	/** La tête touche le sol, rebondit, puis se pose. */
	private static final float BOUNCE_TICKS = 7.0F;
	private static final float BOUNCE_HEIGHT = 0.16F;
	/** Hauteur des yeux d'une tête couchée par terre. */
	private static final float LYING_HEIGHT = 0.27F;
	private static final float LYING_ROLL = 80.0F;
	private static final float LYING_PITCH = -3.0F;
	/** Il part à la renverse, face au ciel. */
	private static final float TOPPLE_PITCH = -58.0F;
	/** Il regarde ses mains en se relevant. */
	private static final float RISING_PITCH = 38.0F;

	private static final double SEARCH_RANGE = 16.0;

	/**
	 * Où est sa tête.
	 *
	 * @param height hauteur des yeux, de 0, au ras du sol, à 1, debout
	 * @param pitch  regard vers le bas, en degrés
	 * @param own    part de son vrai regard, de 0 à 1
	 * @param roll   tête penchée sur le côté, en degrés
	 */
	public record Head(float height, float pitch, float own, float roll) {
		public float eyeHeight(float standing) {
			return Mth.lerp(height, LYING_HEIGHT, standing);
		}

		public float pitch(float standing) {
			return Mth.lerp(own, pitch, standing);
		}
	}

	private KnockdownView() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			LocalPlayer player = minecraft.player;
			if (player != null && !minecraft.isPaused()) {
				tick(player);
			}
		});
	}

	private static void tick(LocalPlayer player) {
		float ticks = Knockdown.ticks(player, 0.0F);
		if (ticks == Knockdown.STANDING) {
			return;
		}
		if (ticks == Knockdown.LANDING) {
			player.playSound(SoundEvents.PLAYER_BIG_FALL, 1.0F, 0.7F);
		}
		if (ticks <= Knockdown.LANDING) {
			faceBeast(player, Knockdown.LANDING + 1.0F - ticks);
		}
	}

	/** En vol, il pivote vers la bête : c'est elle qu'il voit une fois par terre. */
	private static void faceBeast(LocalPlayer player, float ticksLeft) {
		player.level().getEntitiesOfClass(HumblerBurrower.class, player.getBoundingBox().inflate(SEARCH_RANGE)).stream()
			.min(Comparator.comparingDouble(player::distanceToSqr))
			.ifPresent(beast -> {
				float wanted = (float) (Mth.atan2(beast.getZ() - player.getZ(), beast.getX() - player.getX()) * Mth.RAD_TO_DEG) - 90.0F;
				player.setYRot(player.getYRot() + Mth.wrapDegrees(wanted - player.getYRot()) / ticksLeft);
			});
	}

	/** Vrai si c'est ce joueur, à cet écran, qui est par terre. */
	public static boolean isLocalPlayerDown() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && Knockdown.isDown(player);
	}

	/** @param ticks temps depuis le choc, voir Knockdown */
	public static Head head(float ticks) {
		if (ticks < Knockdown.LANDING) {
			float fall = ticks / Knockdown.LANDING;
			float topple = ease(fall / 0.55F);
			float drop = Mth.square(Mth.clamp((fall - 0.35F) / 0.65F, 0.0F, 1.0F));
			return new Head(1.0F - drop, Mth.lerp(drop, TOPPLE_PITCH, LYING_PITCH), 1.0F - topple, LYING_ROLL * (0.18F * topple + 0.82F * drop));
		}
		if (ticks < Knockdown.RISING) {
			float down = ticks - Knockdown.LANDING;
			float bounce = down < BOUNCE_TICKS ? Mth.sin(Mth.PI * down / BOUNCE_TICKS) : 0.0F;
			float dazed = Mth.clamp((down - BOUNCE_TICKS) / 10.0F, 0.0F, 1.0F) * Mth.clamp((Knockdown.RISING - ticks) / 6.0F, 0.0F, 1.0F);
			return new Head(bounce * BOUNCE_HEIGHT, LYING_PITCH - 7.0F * bounce + 2.0F * dazed * Mth.sin(down * 0.23F), 0.0F,
				LYING_ROLL - 14.0F * bounce + 4.0F * dazed * Mth.sin(down * 0.17F));
		}
		float rise = (ticks - Knockdown.RISING) / (Knockdown.END - Knockdown.RISING);
		float push = ease(rise / 0.45F);
		float stand = ease((rise - 0.35F) / 0.65F);
		return new Head(0.22F * push + 0.78F * stand, Mth.lerp(push, LYING_PITCH, RISING_PITCH), stand, LYING_ROLL * (1.0F - ease(rise / 0.75F)));
	}

	/** De combien ses mains sortent de l'écran, de 0 à 1 : il ne tient plus rien devant lui. */
	public static float handsAway(float ticks) {
		return ticks == Knockdown.STANDING ? 0.0F : ease(ticks / 6.0F) * (1.0F - ease((ticks - Knockdown.RISING - 6.0F) / 9.0F));
	}

	/** De combien son corps est couché, de 0, debout, à 1 : c'est ce que voient les autres joueurs. */
	public static float lying(float ticks) {
		return ticks == Knockdown.STANDING ? 0.0F : ease(ticks / Knockdown.LANDING) * (1.0F - ease((ticks - Knockdown.RISING) / (Knockdown.END - Knockdown.RISING)));
	}

	static float ease(float progress) {
		return Mth.smoothstep(Mth.clamp(progress, 0.0F, 1.0F));
	}
}
