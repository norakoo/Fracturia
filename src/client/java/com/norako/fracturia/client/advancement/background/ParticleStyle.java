package com.norako.fracturia.client.advancement.background;

/**
 * Particules ambiantes d'une catégorie (poussière, braises, lucioles...).
 *
 * @param color     couleur principale (ARGB)
 * @param altColor  seconde couleur, pour varier (ARGB)
 * @param count     nombre de particules (plafonné par {@link AmbientParticles#MAX})
 * @param speedX    vitesse horizontale, en pixels d'interface par seconde
 * @param speedY    vitesse verticale, en pixels d'interface par seconde (négatif = monte)
 * @param wobble    amplitude du léger balancement, en pixels d'interface
 * @param twinkle   scintillement (lucioles, étoiles)
 * @param depth     part du mouvement de la caméra suivie par les particules
 */
public record ParticleStyle(int color, int altColor, int count, float speedX, float speedY, float wobble, boolean twinkle, float depth) {
}
