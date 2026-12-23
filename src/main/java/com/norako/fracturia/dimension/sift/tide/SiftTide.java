package com.norako.fracturia.dimension.sift.tide;

import net.minecraft.world.level.Level;

/**
 * Les trois marées du Sift, dans l'ordre où elles se suivent. Leurs couleurs sont dans timeline/sift_tides.json.
 */
public enum SiftTide {
	FLUX("flux", 300, 1.0F, 0),
	PROSPERITY("prosperity", 12300, 2.0F, 0),
	ENDURANCE("endurance", 18300, 0.5F, 10);

	/** Durée des trois marées réunies. */
	private static final int PERIOD = 24000;

	private final String id;
	/** Le milieu du fondu entre deux marées. */
	private final int start;
	private final float soulMultiplier;
	private final int maxCorrupted;

	SiftTide(String id, int start, float soulMultiplier, int maxCorrupted) {
		this.id = id;
		this.start = start;
		this.soulMultiplier = soulMultiplier;
		this.maxCorrupted = maxCorrupted;
	}

	/** La marée en cours. Marche aussi côté client. */
	public static SiftTide current(Level sift) {
		long time = Math.floorMod(sift.getDefaultClockTime(), PERIOD);
		SiftTide current = ENDURANCE;
		for (SiftTide tide : values()) {
			if (time >= tide.start) {
				current = tide;
			}
		}
		return current;
	}

	public String id() {
		return id;
	}

	/** Multiplie les âmes libérées par les mobs. */
	public float soulMultiplier() {
		return soulMultiplier;
	}

	/** Nombre de corrompus autour d'un joueur, au plus. Zéro : aucun n'apparaît pendant cette marée. */
	public int maxCorrupted() {
		return maxCorrupted;
	}
}
