package com.norako.fracturia.dimension.sift.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Les âmes d'un joueur et les Cœurs de boss qui ont agrandi sa lanterne. Immuable : chaque changement renvoie une nouvelle instance.
 */
public record SoulReserve(int souls, List<BossHeart> hearts) {
	/** La lanterne de départ. */
	public static final int BASE_CAPACITY = 100;
	public static final SoulReserve EMPTY = new SoulReserve(0, List.of());

	public static final Codec<SoulReserve> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.INT.optionalFieldOf("souls", 0).forGetter(SoulReserve::souls),
		BossHeart.CODEC.listOf().optionalFieldOf("hearts", List.of()).forGetter(SoulReserve::hearts)
	).apply(instance, SoulReserve::new));

	public static final StreamCodec<ByteBuf, SoulReserve> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, SoulReserve::souls,
		BossHeart.STREAM_CODEC.apply(ByteBufCodecs.list()), SoulReserve::hearts,
		SoulReserve::new
	);

	public SoulReserve {
		hearts = hearts.stream().distinct().toList();
		souls = Mth.clamp(souls, 0, capacity(hearts));
	}

	/** Combien d'âmes la lanterne peut porter. */
	public int capacity() {
		return capacity(hearts);
	}

	private static int capacity(List<BossHeart> hearts) {
		return BASE_CAPACITY + hearts.stream().mapToInt(BossHeart::capacity).sum();
	}

	public SoulReserve withSouls(int amount) {
		return new SoulReserve(amount, hearts);
	}

	public SoulReserve withHeart(BossHeart heart) {
		List<BossHeart> more = new ArrayList<>(hearts);
		more.add(heart);
		return new SoulReserve(souls, more);
	}

	/** Remplissage de la lanterne, de 0 à 1. */
	public float fill() {
		return (float) souls / capacity();
	}
}
