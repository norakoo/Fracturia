package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Ouverture qui s'ouvre au milieu d'une zone (écran de mort, bande d'annonce des succès) : une
 * fissure part du centre vers les bords, puis s'ouvre ; le contenu est dessiné dedans. Chaque
 * dimension a la sienne (fracture, pierre brisée, magma, portail de l'End, sculk).
 */
public interface Breach {
	/** Tire une nouvelle forme pour une zone de cette taille. */
	void build(int width, int height);

	/** Centre vertical de l'ouverture dans la colonne {@code x}. */
	float centerY(int x);

	/**
	 * @param length    part de la largeur déjà fissurée, depuis le centre (0 à 1)
	 * @param halfOpen  demi-hauteur de l'ouverture au milieu, en pixels (0 = simple fissure)
	 * @param alpha     opacité de l'ensemble
	 * @param time      temps en secondes, pour les animations
	 */
	void extract(GuiGraphicsExtractor graphics, float length, float halfOpen, float alpha, float time);
}
