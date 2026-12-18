package com.norako.fracturia.progression;

import com.norako.fracturia.lore.CelestialExecutor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Point d'entrée unique pour faire avancer la progression d'un joueur.
 * Utilisé par les boss (victoire) et par les commandes de test.
 */
public final class FracturiaProgression {
	private FracturiaProgression() {
	}

	public static PlayerProgress get(ServerPlayer player) {
		return player.getAttachedOrCreate(FracturiaAttachments.PLAYER_PROGRESS);
	}

	/**
	 * Enregistre la victoire d'un joueur contre un Exécuteur Céleste.
	 *
	 * @return {@code true} si c'est sa première victoire contre cet Exécuteur
	 */
	public static boolean recordDefeat(ServerPlayer player, CelestialExecutor executor) {
		PlayerProgress progress = get(player);
		if (progress.hasDefeated(executor)) {
			return false;
		}
		player.setAttached(FracturiaAttachments.PLAYER_PROGRESS, progress.withDefeated(executor));
		return true;
	}

	/** Nom traduit d'un Exécuteur Céleste. */
	public static Component executorName(CelestialExecutor executor) {
		return Component.translatable("lore.fracturia.executor." + executor.id());
	}
}
