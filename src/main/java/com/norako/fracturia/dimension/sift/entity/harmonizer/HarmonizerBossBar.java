package com.norako.fracturia.dimension.sift.entity.harmonizer;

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

/** La barre de boss d'un Harmonizer, côté serveur. Seuls les joueurs proches la voient. */
public final class HarmonizerBossBar {
	/** Le client dessine ce nom avec sa propre image ; une étiquette le remplace par un texte normal. */
	public static final String NAME = "Harmonizer, the Grand Sifter";
	public static final Identifier STYLE = Fracturia.id("harmonizer");

	private static final double SHOW_RANGE = 40.0;
	/** Un peu plus loin que l'apparition, pour que la barre ne clignote pas à la limite. */
	private static final double HIDE_RANGE = 56.0;

	private final Harmonizer harmonizer;
	private final ServerBossEvent event = new ServerBossEvent(UUID.randomUUID(), Component.literal(NAME),
		BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

	HarmonizerBossBar(Harmonizer harmonizer) {
		this.harmonizer = harmonizer;
	}

	void tick(ServerLevel level) {
		Component customName = harmonizer.getCustomName();
		event.setName(customName != null ? customName : Component.literal(NAME));
		event.setProgress(harmonizer.getHealth() / harmonizer.getMaxHealth());
		for (ServerPlayer player : List.copyOf(event.getPlayers())) {
			if (player.level() != level || !harmonizer.closerThan(player, HIDE_RANGE)) {
				event.removePlayer(player);
			}
		}
		for (ServerPlayer player : level.players()) {
			if (harmonizer.closerThan(player, SHOW_RANGE) && !event.getPlayers().contains(player)) {
				ServerPlayNetworking.send(player, new BossBarStylePayload(event.getId(), STYLE));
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
