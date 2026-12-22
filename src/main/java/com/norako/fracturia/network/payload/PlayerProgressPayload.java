package com.norako.fracturia.network.payload;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.progression.PlayerProgress;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Message envoyé du serveur au client : la progression Fracturia du joueur (Exécuteurs vaincus et
 * découverts, dimensions visitées), pour que les écrans puissent l'afficher.
 * Envoyé à la connexion et à chaque changement.
 */
public record PlayerProgressPayload(List<String> defeated, List<String> discovered, List<Identifier> visited) implements CustomPacketPayload {
	public static final Type<PlayerProgressPayload> TYPE = new Type<>(Fracturia.id("player_progress"));

	public static final StreamCodec<ByteBuf, PlayerProgressPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerProgressPayload::defeated,
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerProgressPayload::discovered,
		Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), PlayerProgressPayload::visited,
		PlayerProgressPayload::new
	);

	public static PlayerProgressPayload of(PlayerProgress progress) {
		return new PlayerProgressPayload(
			progress.defeatedExecutors().stream().map(CelestialExecutor::id).toList(),
			progress.discoveredExecutors().stream().map(CelestialExecutor::id).toList(),
			List.copyOf(progress.visitedDimensions())
		);
	}

	/** Reconstruit la progression côté client (les identifiants inconnus sont ignorés). */
	public PlayerProgress toProgress() {
		return new PlayerProgress(executors(defeated), executors(discovered), Set.copyOf(visited));
	}

	private static Set<CelestialExecutor> executors(List<String> ids) {
		Set<CelestialExecutor> result = new HashSet<>();
		for (CelestialExecutor executor : CelestialExecutor.values()) {
			if (ids.contains(executor.id())) {
				result.add(executor);
			}
		}
		return result;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
