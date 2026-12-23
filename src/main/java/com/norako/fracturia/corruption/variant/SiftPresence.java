package com.norako.fracturia.corruption.variant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Place d'une créature corrompue dans le Sift.
 *
 * @param souls  nombre d'âmes qu'elle libère en y mourant, avant l'effet de la marée
 * @param weight fréquence de son apparition par rapport aux autres ; à 0, elle n'y apparaît jamais d'elle-même
 */
public record SiftPresence(int souls, int weight) {
	public static final SiftPresence DEFAULT = new SiftPresence(2, 0);

	private static final Codec<Integer> COUNT = Codec.intRange(0, 10000);

	public static final Codec<SiftPresence> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		COUNT.optionalFieldOf("souls", DEFAULT.souls).forGetter(SiftPresence::souls),
		COUNT.optionalFieldOf("weight", DEFAULT.weight).forGetter(SiftPresence::weight)
	).apply(instance, SiftPresence::new));
}
