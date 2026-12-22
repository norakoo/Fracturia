package com.norako.fracturia.network.payload;

import com.norako.fracturia.Fracturia;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Message envoyé du serveur au client : la progression réelle de chaque arbre d'avancements.
 *
 * <p>Le client ne connaît que les avancements que Minecraft lui a déjà montrés. Seul le serveur
 * connaît le vrai total d'un arbre : il l'envoie ici, compté selon les règles de
 * {@code AdvancementCountRules}.
 */
public record AdvancementCountsPayload(List<RootCount> counts) implements CustomPacketPayload {
	public static final Type<AdvancementCountsPayload> TYPE = new Type<>(Fracturia.id("advancement_counts"));

	public static final StreamCodec<ByteBuf, AdvancementCountsPayload> CODEC = RootCount.CODEC
		.apply(ByteBufCodecs.list())
		.map(AdvancementCountsPayload::new, AdvancementCountsPayload::counts);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * @param root     racine de l'arbre
	 * @param obtained avancements obtenus comptés
	 * @param total    avancements comptés dans l'arbre
	 */
	public record RootCount(Identifier root, int obtained, int total) {
		public static final StreamCodec<ByteBuf, RootCount> CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, RootCount::root,
			ByteBufCodecs.VAR_INT, RootCount::obtained,
			ByteBufCodecs.VAR_INT, RootCount::total,
			RootCount::new
		);
	}
}
