package com.norako.fracturia.progression;

import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.network.payload.PlayerProgressPayload;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Point d'entrée unique pour lire et faire avancer la progression d'un joueur.
 * Chaque changement est sauvegardé et envoyé au client (pour le menu pause).
 */
public final class FracturiaProgression {
	/** Toutes les secondes, on regarde dans quelle dimension est chaque joueur. */
	private static final int VISIT_CHECK_INTERVAL = 20;

	private FracturiaProgression() {
	}

	/**
	 * À appeler au démarrage du mod : synchronise la progression à la connexion et retient les
	 * dimensions visitées. La dimension de chaque joueur est vérifiée une fois par seconde, ce qui
	 * couvre tous les cas (portails, téléportation, réapparition, connexion) sans en oublier.
	 */
	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % VISIT_CHECK_INTERVAL != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				recordVisit(player, player.level().dimension().identifier());
			}
		});
	}

	public static PlayerProgress get(ServerPlayer player) {
		return player.getAttachedOrCreate(FracturiaAttachments.PLAYER_PROGRESS);
	}

	/**
	 * Enregistre la victoire d'un joueur contre un Exécuteur Céleste (il devient aussi découvert).
	 *
	 * @return {@code true} si c'est sa première victoire contre cet Exécuteur
	 */
	public static boolean recordDefeat(ServerPlayer player, CelestialExecutor executor) {
		PlayerProgress progress = get(player);
		if (progress.hasDefeated(executor)) {
			return false;
		}
		set(player, progress.withDefeated(executor));
		return true;
	}

	/** Révèle un Exécuteur Céleste au joueur. @return {@code true} s'il ne le connaissait pas. */
	public static boolean recordDiscovery(ServerPlayer player, CelestialExecutor executor) {
		PlayerProgress progress = get(player);
		if (progress.hasDiscovered(executor)) {
			return false;
		}
		set(player, progress.withDiscovered(executor));
		return true;
	}

	/** Note qu'un joueur est entré dans une dimension. @return {@code true} si c'est la première fois. */
	public static boolean recordVisit(ServerPlayer player, Identifier dimension) {
		PlayerProgress progress = get(player);
		if (progress.hasVisited(dimension)) {
			return false;
		}
		set(player, progress.withVisited(dimension));
		return true;
	}

	/** Remplace toute la progression (commandes de test). */
	public static void set(ServerPlayer player, PlayerProgress progress) {
		player.setAttached(FracturiaAttachments.PLAYER_PROGRESS, progress);
		sync(player);
	}

	/** Envoie la progression au client, s'il a Fracturia. */
	public static void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, PlayerProgressPayload.TYPE)) {
			ServerPlayNetworking.send(player, PlayerProgressPayload.of(get(player)));
		}
	}

	/** Nom traduit d'un Exécuteur Céleste. */
	public static Component executorName(CelestialExecutor executor) {
		return Component.translatable("lore.fracturia.executor." + executor.id());
	}
}
