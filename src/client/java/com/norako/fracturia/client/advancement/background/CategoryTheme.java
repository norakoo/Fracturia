package com.norako.fracturia.client.advancement.background;

import java.util.List;

/**
 * Ambiance visuelle d'une catégorie : ciel en dégradé, plans de parallaxe (du plus lointain au
 * plus proche), particules et voile sombre qui garde les avancements lisibles.
 *
 * @param skyTop    couleur du haut du ciel (RGB)
 * @param skyBottom couleur du bas du ciel (RGB)
 * @param layers    plans, du fond vers l'avant
 * @param particles particules ambiantes
 * @param veil      voile posé par-dessus le fond (ARGB, alpha = opacité)
 */
public record CategoryTheme(int skyTop, int skyBottom, List<ParallaxLayer> layers, ParticleStyle particles, int veil) {
}
