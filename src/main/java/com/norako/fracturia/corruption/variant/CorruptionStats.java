package com.norako.fracturia.corruption.variant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Multiplicateurs de statistiques d'une variante corrompue. Une valeur absente du JSON prend celle de
 * {@link #DEFAULT}.
 *
 * @param health vie maximale
 * @param damage dégâts au corps à corps
 * @param speed  vitesse réelle de déplacement au sol
 * @param armor  armure naturelle (celle de l'équipement s'ajoute puis est multipliée aussi)
 */
public record CorruptionStats(double health, double damage, double speed, double armor) {
	/** Un mob corrompu est deux fois plus fort, mais garde sa vitesse. */
	public static final CorruptionStats DEFAULT = new CorruptionStats(2.0, 2.0, 1.0, 2.0);

	private static final Codec<Double> MULTIPLIER = Codec.doubleRange(0.1, 100.0);

	public static final Codec<CorruptionStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		MULTIPLIER.optionalFieldOf("health", DEFAULT.health).forGetter(CorruptionStats::health),
		MULTIPLIER.optionalFieldOf("damage", DEFAULT.damage).forGetter(CorruptionStats::damage),
		MULTIPLIER.optionalFieldOf("speed", DEFAULT.speed).forGetter(CorruptionStats::speed),
		MULTIPLIER.optionalFieldOf("armor", DEFAULT.armor).forGetter(CorruptionStats::armor)
	).apply(instance, CorruptionStats::new));

	/**
	 * Multiplicateur à appliquer à l'attribut de vitesse. Au sol, un mob avance proportionnellement
	 * au carré de cet attribut : pour aller 2 fois plus vite, il faut le multiplier par √2.
	 */
	public double speedAttribute() {
		return Math.sqrt(speed);
	}
}
