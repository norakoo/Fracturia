package com.norako.fracturia.dimension.sift.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Les âmes d'un joueur et la place dans sa lanterne. Immuable : chaque changement renvoie une nouvelle instance.
 */
public record SoulReserve(int souls, int capacity) {
	/** La lanterne de départ. Des améliorations l'agrandiront. */
	public static final int BASE_CAPACITY = 100;
	public static final SoulReserve EMPTY = new SoulReserve(0, BASE_CAPACITY);

	public static final Codec<SoulReserve> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.INT.optionalFieldOf("souls", 0).forGetter(SoulReserve::souls),
		Codec.INT.optionalFieldOf("capacity", BASE_CAPACITY).forGetter(SoulReserve::capacity)
	).apply(instance, SoulReserve::new));

	public static final StreamCodec<ByteBuf, SoulReserve> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, SoulReserve::souls,
		ByteBufCodecs.VAR_INT, SoulReserve::capacity,
		SoulReserve::new
	);

	public SoulReserve {
		capacity = Math.max(1, capacity);
		souls = Mth.clamp(souls, 0, capacity);
	}

	public SoulReserve withSouls(int amount) {
		return new SoulReserve(amount, capacity);
	}

	/** Remplissage de la lanterne, de 0 à 1. */
	public float fill() {
		return (float) souls / capacity;
	}
}
