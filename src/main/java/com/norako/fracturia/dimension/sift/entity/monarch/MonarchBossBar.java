package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.Fracturia;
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

/** La barre de boss du Monarch ou de son Echo, côté serveur. */
public final class MonarchBossBar {
	/**
	 * @param name  le client dessine ce nom avec sa propre image ; une étiquette le remplace par un texte normal
	 * @param style les images de la barre
	 */
	public record Look(String name, Identifier style) {
	}

	public static final Look MONARCH = new Look("Monarch, the Sovereign", Fracturia.id("monarch"));
	/** Cette barre-là s'affiche à côté de la première. */
	public static final Look ECHO = new Look("Monarch Echo", Fracturia.id("monarch_echo"));

	private static final double SHOW_RANGE = 48.0;
	/** Un peu plus loin que l'apparition, pour que la barre ne clignote pas à la limite. */
	private static final double HIDE_RANGE = 64.0;

	private final MonarchBody monarch;
	private final Look look;
	private final ServerBossEvent event;

	MonarchBossBar(MonarchBody monarch, Look look) {
		this.monarch = monarch;
		this.look = look;
		event = new ServerBossEvent(UUID.randomUUID(), Component.literal(look.name), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
	}

	void tick(ServerLevel level) {
		Component customName = monarch.getCustomName();
		event.setName(customName != null ? customName : Component.literal(look.name));
		event.setProgress(monarch.getHealth() / monarch.getMaxHealth());
		for (ServerPlayer player : List.copyOf(event.getPlayers())) {
			if (player.level() != level || !monarch.closerThan(player, HIDE_RANGE)) {
				event.removePlayer(player);
			}
		}
		for (ServerPlayer player : level.players()) {
			if (monarch.closerThan(player, SHOW_RANGE) && !event.getPlayers().contains(player)) {
				ServerPlayNetworking.send(player, new BossBarStylePayload(event.getId(), look.style));
				event.addPlayer(player);
			}
		}
	}

	/** Il a disparu pour ce joueur : mort, ou trop loin. */
	void hide(ServerPlayer player) {
		event.removePlayer(player);
	}

	void close() {
		event.removeAllPlayers();
	}
}
