package com.norako.fracturia.client.dimension.sift.item;

import com.norako.fracturia.dimension.sift.item.PlumeDash;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Fait foncer le joueur qui vient d'utiliser la Plume du Monarch : c'est toujours lui, et non le serveur, qui calcule ses pas. */
public final class PlumeDashMotion {
	/** Un départ plus vieux que cela n'est plus rejoué, par exemple après un changement de monde. */
	private static final int STALE_TICKS = 40;

	private static PlumeDash current;
	/** Pas qu'il reste à faire, le dernier servant à freiner. */
	private static int stepsLeft;

	private PlumeDashMotion() {
	}

	public static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(PlumeDashMotion::tick);
	}

	private static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null || !player.isAlive()) {
			current = null;
			stepsLeft = 0;
			return;
		}
		if (minecraft.isPaused()) {
			return;
		}
		PlumeDash dash = player.getAttached(FracturiaAttachments.PLUME_DASH);
		if (dash != null && !dash.equals(current)) {
			current = dash;
			stepsLeft = player.level().getGameTime() - dash.start() < STALE_TICKS ? PlumeDash.TICKS + 1 : 0;
		}
		if (stepsLeft > 0) {
			stepsLeft--;
			player.setDeltaMovement(current.way().scale(stepsLeft > 0 ? PlumeDash.SPEED : PlumeDash.EXIT_SPEED));
		}
	}
}
