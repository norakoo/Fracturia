package com.norako.fracturia.dimension.sift.soul;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** Le Cœur laissé par chaque boss du Sift. Chacun agrandit la lanterne à âmes, une seule fois par joueur. */
public enum BossHeart implements StringRepresentable {
	HARMONIZER("harmonizer", 25),
	BURROWER("burrower", 25),
	WARDEN("warden", 50),
	IMAGO("imago", 50),
	MONARCH("monarch", 100);

	public static final Codec<BossHeart> CODEC = StringRepresentable.fromEnum(BossHeart::values);
	public static final StreamCodec<ByteBuf, BossHeart> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(index -> values()[index], BossHeart::ordinal);

	private final String name;
	private final int capacity;

	BossHeart(String name, int capacity) {
		this.name = name;
		this.capacity = capacity;
	}

	/** Combien d'âmes de plus la lanterne peut porter. */
	public int capacity() {
		return capacity;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
