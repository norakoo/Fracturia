package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.network.payload.BossBarGaugePayload;
import com.norako.fracturia.network.payload.BossBarStylePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.List;
import java.util.UUID;

/** La barre de boss d'un Humbler Burrower, côté serveur. La nageoire au milieu montre l'état de son épine. */
public final class HumblerBurrowerBossBar {
	/** Le client dessine ce nom avec sa propre image ; une étiquette le remplace par un texte normal. */
	public static final String NAME = "Humbler Burrower, the Digger";
	public static final Identifier STYLE = Fracturia.id("humbler_burrower");

	private static final double SHOW_RANGE = 40.0;
	/** Un peu plus loin que l'apparition, pour que la barre ne clignote pas à la limite. */
	private static final double HIDE_RANGE = 56.0;

	private final HumblerBurrower burrower;
	private final ServerBossEvent event = new ServerBossEvent(UUID.randomUUID(), Component.literal(NAME),
		BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
	/** Dernier état de l'épine envoyé aux joueurs. */
	private float sentSpine = 1.0F;

	HumblerBurrowerBossBar(HumblerBurrower burrower) {
		this.burrower = burrower;
	}

	void tick(ServerLevel level) {
		Component customName = burrower.getCustomName();
		event.setName(customName != null ? customName : Component.literal(NAME));
		event.setProgress(burrower.getHealth() / burrower.getMaxHealth());
		for (ServerPlayer player : List.copyOf(event.getPlayers())) {
			if (player.level() != level || !burrower.closerThan(player, HIDE_RANGE)) {
				event.removePlayer(player);
			}
		}
		float spine = burrower.spine();
		if (spine != sentSpine) {
			sentSpine = spine;
			event.getPlayers().forEach(this::sendSpine);
		}
		for (ServerPlayer player : level.players()) {
			if (burrower.closerThan(player, SHOW_RANGE) && !event.getPlayers().contains(player)) {
				ServerPlayNetworking.send(player, new BossBarStylePayload(event.getId(), STYLE));
				sendSpine(player);
				event.addPlayer(player);
			}
		}
	}

	private void sendSpine(ServerPlayer player) {
		ServerPlayNetworking.send(player, new BossBarGaugePayload(event.getId(), sentSpine));
	}

	/** Il a disparu pour ce joueur : mort, ou trop loin. */
	void hide(ServerPlayer player) {
		event.removePlayer(player);
	}

	void close() {
		event.removeAllPlayers();
	}
}
