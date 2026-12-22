package com.norako.fracturia.network.payload;

import com.norako.fracturia.Fracturia;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Message envoyé du serveur au client : « la barre de boss barId utilise le style style ».
 * Le client s'en sert pour dessiner la barre avec les textures de Fracturia.
 */
public record BossBarStylePayload(UUID barId, Identifier style) implements CustomPacketPayload {
	public static final Type<BossBarStylePayload> TYPE = new Type<>(Fracturia.id("boss_bar_style"));

	public static final StreamCodec<ByteBuf, BossBarStylePayload> CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, BossBarStylePayload::barId,
		Identifier.STREAM_CODEC, BossBarStylePayload::style,
		BossBarStylePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
