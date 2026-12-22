package com.norako.fracturia.corruption.revival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Chances qu'une créature qui meurt près du Sculk revive corrompue. Une valeur absente du JSON prend celle de
 * {@link #DEFAULT}.
 *
 * @param radius         distance maximale du Sculk, en blocs
 * @param chance         probabilité à cette distance (0 à 1)
 * @param touchingChance probabilité si la créature touche du Sculk (0 à 1)
 */
public record RevivalRules(int radius, float chance, float touchingChance) {
	public static final RevivalRules DEFAULT = new RevivalRules(4, 0.6f, 0.9f);

	private static final Codec<Float> PROBABILITY = Codec.floatRange(0.0f, 1.0f);

	public static final Codec<RevivalRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.intRange(0, 16).optionalFieldOf("radius", DEFAULT.radius).forGetter(RevivalRules::radius),
		PROBABILITY.optionalFieldOf("chance", DEFAULT.chance).forGetter(RevivalRules::chance),
		PROBABILITY.optionalFieldOf("touching_chance", DEFAULT.touchingChance).forGetter(RevivalRules::touchingChance)
	).apply(instance, RevivalRules::new));
}
