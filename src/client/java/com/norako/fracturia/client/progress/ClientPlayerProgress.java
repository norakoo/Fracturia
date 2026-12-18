package com.norako.fracturia.client.progress;

import com.norako.fracturia.network.PlayerProgressPayload;
import com.norako.fracturia.progression.PlayerProgress;

/**
 * Progression Fracturia du joueur, reçue du serveur ({@link PlayerProgressPayload}).
 * Lue par les écrans (onglet des dimensions et des Exécuteurs du menu pause).
 * Vide tant que rien n'est reçu (serveur sans Fracturia, par exemple).
 */
public final class ClientPlayerProgress {
	private static PlayerProgress progress = PlayerProgress.EMPTY;

	private ClientPlayerProgress() {
	}

	public static PlayerProgress get() {
		return progress;
	}

	public static void update(PlayerProgressPayload payload) {
		progress = payload.toProgress();
	}

	public static void clear() {
		progress = PlayerProgress.EMPTY;
	}
}
