package com.norako.fracturia.registry;

import com.mojang.serialization.Codec;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.variant.CorruptionState;
import com.norako.fracturia.progression.PlayerProgress;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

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

	/** Moment (temps de jeu du monde) où une créature tombée près du Sculk se relève corrompue. */
	public static final AttachmentType<Long> REVIVAL_END = AttachmentRegistry.create(
		Fracturia.id("revival_end"),
		builder -> builder
			.persistent(Codec.LONG)
			.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
	);

	/** Moment jusqu'auquel une créature ne peut pas appeler les autres (non sauvegardé). */
	public static final AttachmentType<Long> CALL_COOLDOWN = AttachmentRegistry.create(Fracturia.id("call_cooldown"));

	private FracturiaAttachments() {
	}

	/** Force le chargement de la classe, donc l'enregistrement des données. */
	public static void register() {
	}
}
