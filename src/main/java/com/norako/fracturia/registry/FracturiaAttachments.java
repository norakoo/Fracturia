package com.norako.fracturia.registry;

import com.mojang.serialization.Codec;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.variant.CorruptionState;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanAction;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanTeleport;
import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.item.PlumeDash;
import com.norako.fracturia.dimension.sift.soul.SoulReserve;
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

	// ===== THE END =====

	/** Le mouvement en cours d'un Enderman (non sauvegardé), envoyé aux joueurs qui le voient pour l'animer. */
	public static final AttachmentType<EndermanAction> ENDERMAN_ACTION = AttachmentRegistry.create(
		Fracturia.id("enderman_action"),
		builder -> builder.syncWith(EndermanAction.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	/** La dernière téléportation d'un Enderman (non sauvegardée), envoyée aux joueurs pour la dessiner. */
	public static final AttachmentType<EndermanTeleport> ENDERMAN_TELEPORT = AttachmentRegistry.create(
		Fracturia.id("enderman_teleport"),
		builder -> builder.syncWith(EndermanTeleport.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	// ===== THE SIFT =====

	/** Les âmes du joueur. Sauvegardées, et envoyées à lui seul pour sa lanterne. */
	public static final AttachmentType<SoulReserve> SOULS = AttachmentRegistry.create(
		Fracturia.id("souls"),
		builder -> builder
			.persistent(SoulReserve.CODEC)
			.syncWith(SoulReserve.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
			.copyOnDeath()
	);

	/** Le mouvement en cours d'un Warden (non sauvegardé), envoyé aux joueurs qui le voient pour l'animer. */
	public static final AttachmentType<WardenAction> WARDEN_ACTION = AttachmentRegistry.create(
		Fracturia.id("warden_action"),
		builder -> builder.syncWith(WardenAction.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	/** Un Sprout aide cette créature en ce moment (non sauvegardé). Envoyé aux joueurs, pour qu'elle clignote. */
	public static final AttachmentType<Boolean> LIFE_LINKED = AttachmentRegistry.create(
		Fracturia.id("life_linked"),
		builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
	);

	/** La mort d'un Sprout a enragé cette créature. Sauvegardé, et envoyé aux joueurs qui la voient. */
	public static final AttachmentType<Boolean> ENRAGED = AttachmentRegistry.create(
		Fracturia.id("enraged"),
		builder -> builder
			.persistent(Codec.BOOL)
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
	);

	/** Quand un mini-boss a invoqué cette créature. Sauvegardé, et envoyé aux joueurs : les Sifters arrivent ainsi en violet. */
	public static final AttachmentType<Long> SUMMONED_AT = AttachmentRegistry.create(
		Fracturia.id("summoned_at"),
		builder -> builder
			.persistent(Codec.LONG)
			.syncWith(ByteBufCodecs.LONG, AttachmentSyncPredicate.all())
	);

	/** Quand un joueur a été projeté au sol (non sauvegardé). Envoyé à tous, pour le montrer par terre. */
	public static final AttachmentType<Long> KNOCKED_DOWN_AT = AttachmentRegistry.create(
		Fracturia.id("knocked_down_at"),
		builder -> builder.syncWith(ByteBufCodecs.LONG, AttachmentSyncPredicate.all())
	);

	/** Jusqu'à quand la chaîne d'un Hunter retient cette créature (non sauvegardé). Envoyé aux joueurs : un joueur lié ne marche plus. */
	public static final AttachmentType<Long> SOUL_BOUND_UNTIL = AttachmentRegistry.create(
		Fracturia.id("soul_bound_until"),
		builder -> builder.syncWith(ByteBufCodecs.LONG, AttachmentSyncPredicate.all())
	);

	/** Jusqu'à quand cette créature brûle du feu des âmes (non sauvegardé). Envoyé aux joueurs, pour dessiner les flammes. */
	public static final AttachmentType<Long> SOUL_FIRE_UNTIL = AttachmentRegistry.create(
		Fracturia.id("soul_fire_until"),
		builder -> builder.syncWith(ByteBufCodecs.LONG, AttachmentSyncPredicate.all())
	);

	/** Quand la Carapace de l'Imago d'un joueur pourra de nouveau lâcher son onde (non sauvegardé). */
	public static final AttachmentType<Long> CARAPACE_READY_AT = AttachmentRegistry.create(Fracturia.id("carapace_ready_at"));

	/** Le dernier élan donné par la Plume du Monarch (non sauvegardé). Envoyé au joueur lui-même, qui se déplace. */
	public static final AttachmentType<PlumeDash> PLUME_DASH = AttachmentRegistry.create(
		Fracturia.id("plume_dash"),
		builder -> builder.syncWith(PlumeDash.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
	);

	private FracturiaAttachments() {
	}

	/** Force le chargement de la classe, donc l'enregistrement des données. */
	public static void register() {
	}
}
