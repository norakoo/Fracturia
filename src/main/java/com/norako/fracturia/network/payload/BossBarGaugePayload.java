package com.norako.fracturia.network.payload;

import com.norako.fracturia.Fracturia;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Message envoyé du serveur au client : « la petite jauge de la barre de boss barId est remplie à value ».
 *
 * @param value de 0, vide, à 1, pleine
 */
public record BossBarGaugePayload(UUID barId, float value) implements CustomPacketPayload {
	public static final Type<BossBarGaugePayload> TYPE = new Type<>(Fracturia.id("boss_bar_gauge"));

	public static final StreamCodec<ByteBuf, BossBarGaugePayload> CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, BossBarGaugePayload::barId,
		ByteBufCodecs.FLOAT, BossBarGaugePayload::value,
		BossBarGaugePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
