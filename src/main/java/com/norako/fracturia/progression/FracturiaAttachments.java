package com.norako.fracturia.progression;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.CorruptionState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Données que Fracturia attache aux joueurs et aux créatures, et sauvegarde avec le monde.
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

	/** Corruption d'une créature. Sauvegardée, et envoyée aux joueurs qui la voient. */
	public static final AttachmentType<CorruptionState> CORRUPTION = AttachmentRegistry.create(
		Fracturia.id("corruption"),
		builder -> builder
			.persistent(CorruptionState.CODEC)
			.syncWith(CorruptionState.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	private FracturiaAttachments() {
	}

	/** Force le chargement de la classe, donc l'enregistrement des données. */
	public static void register() {
	}
}
