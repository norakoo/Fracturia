package com.norako.fracturia.entity.boss;

/**
 * Calcul des phases d'un boss à partir de sa vie.
 *
 * <p>Un boss a toujours une phase 0, au début du combat. Chaque seuil ajoute une phase :
 * avec les seuils {0.66, 0.33}, le boss passe en phase 1 à 66 % de vie et en phase 2 à 33 %.
 * Les seuils doivent être rangés du plus haut au plus bas, entre 0 et 1.
 */
public final class BossPhases {
	private BossPhases() {
	}

	/** Phase correspondant à une vie donnée (entre 0 et 1). */
	public static int phaseFor(float healthRatio, float[] thresholds) {
		int phase = 0;
		for (float threshold : thresholds) {
			if (healthRatio <= threshold) {
				phase++;
			}
		}
		return phase;
	}
}
