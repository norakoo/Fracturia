package com.norako.fracturia.network.payload;

import com.norako.fracturia.Fracturia;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Message envoyé à tous les joueurs quand un Monarch tombe loin d'un nid : « il est ici ». */
public record MonarchArrivalPayload(BlockPos pos) implements CustomPacketPayload {
	public static final Type<MonarchArrivalPayload> TYPE = new Type<>(Fracturia.id("monarch_arrival"));

	public static final StreamCodec<ByteBuf, MonarchArrivalPayload> CODEC =
		BlockPos.STREAM_CODEC.map(MonarchArrivalPayload::new, MonarchArrivalPayload::pos);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
