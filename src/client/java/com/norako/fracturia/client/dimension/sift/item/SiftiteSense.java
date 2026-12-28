package com.norako.fracturia.client.dimension.sift.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.registry.FracturiaItems;
import com.norako.fracturia.registry.FracturiaSounds;
import com.norako.fracturia.registry.FracturiaTags;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * La pioche en Résonite, ou en Siftite, vibre et tinte près d'un filon de Siftite : plus il est proche, plus c'est rapide et aigu.
 */
public final class SiftiteSense {
	/** Portée, en blocs. */
	private static final int RANGE = 8;
	private static final int SCAN_TICKS = 5;
	/** Temps entre deux tintements, tout près puis au plus loin. */
	private static final int FASTEST = 7;
	private static final int SLOWEST = 34;
	private static final int SHAKE_TICKS = 6;

	/** Distance du filon le plus proche, ou -1 s'il n'y en a pas. */
	private static double distance = -1.0;
	private static int scan;
	private static int sinceHum;
	private static int shake;

	private SiftiteSense() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SiftiteSense::tick);
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.isPaused()) {
			return;
		}
		LocalPlayer player = minecraft.player;
		if (player == null || player.isSpectator() || !senses(player.getMainHandItem())) {
			distance = -1.0;
			scan = 0;
			shake = 0;
			return;
		}
		if (shake > 0) {
			shake--;
		}
		sinceHum++;
		if (--scan <= 0) {
			scan = SCAN_TICKS;
			distance = nearest(player);
		}
		if (distance < 0.0) {
			return;
		}
		float near = (float) Mth.clamp(1.0 - distance / RANGE, 0.0, 1.0);
		if (sinceHum >= Mth.lerpInt(near, SLOWEST, FASTEST)) {
			sinceHum = 0;
			shake = SHAKE_TICKS;
			player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), FracturiaSounds.RESONITE_HUM, SoundSource.PLAYERS,
				0.35F + 0.45F * near, 0.8F + 0.8F * near, false);
		}
	}

	private static boolean senses(ItemStack stack) {
		return stack.is(FracturiaItems.RESONITE_PICKAXE) || stack.is(FracturiaItems.SIFTITE_PICKAXE);
	}

	private static double nearest(LocalPlayer player) {
		BlockPos center = BlockPos.containing(player.getEyePosition());
		double best = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RANGE, -RANGE, -RANGE), center.offset(RANGE, RANGE, RANGE))) {
			double squared = pos.distSqr(center);
			if (squared < best && squared <= RANGE * RANGE && player.level().getBlockState(pos).is(FracturiaTags.SIFTITE_ORES)) {
				best = squared;
			}
		}
		return best == Double.MAX_VALUE ? -1.0 : Math.sqrt(best);
	}

	/** Fait trembler la pioche dans la main, à la première personne. */
	public static void shake(PoseStack poseStack, ItemStack item, float partialTicks) {
		if (shake <= 0 || !senses(item)) {
			return;
		}
		float left = Math.max(0.0F, shake - partialTicks);
		float strength = 0.012F * left / SHAKE_TICKS;
		poseStack.translate(Mth.sin(left * 5.0F) * strength, Mth.cos(left * 6.5F) * strength, 0.0F);
	}
}
