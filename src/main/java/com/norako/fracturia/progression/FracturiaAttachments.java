package com.norako.fracturia.progression;

import com.norako.fracturia.Fracturia;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Données que Fracturia attache aux joueurs et sauvegarde avec le monde.
 */
public final class FracturiaAttachments {
	/** Progression du joueur. Sauvegardée, et conservée quand le joueur meurt. */
	public static final AttachmentType<PlayerProgress> PLAYER_PROGRESS = AttachmentRegistry.create(
		Fracturia.id("player_progress"),
		builder -> builder
			.persistent(PlayerProgress.CODEC)
			.initializer(() -> PlayerProgress.EMPTY)
			.copyOnDeath()
	);

	private FracturiaAttachments() {
	}

	/** Force le chargement de la classe, donc l'enregistrement des données. */
	public static void register() {
	}
}
