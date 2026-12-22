package com.norako.fracturia.corruption.variant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * État enregistré sur une créature corrompue.
 *
 * @param level niveau de corruption, toujours 1 pour l'instant (réservé à d'éventuels stades)
 */
public record CorruptionState(int level) {
	public static final CorruptionState CORRUPTED = new CorruptionState(1);

	public static final Codec<CorruptionState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("level", 1).forGetter(CorruptionState::level)
	).apply(instance, CorruptionState::new));

	public static final StreamCodec<ByteBuf, CorruptionState> STREAM_CODEC =
		ByteBufCodecs.VAR_INT.map(CorruptionState::new, CorruptionState::level);
}
