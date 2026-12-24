package com.norako.fracturia.client.hud.bossbar;

import net.minecraft.resources.Identifier;

/**
 * Nom de boss dessiné à la main, affiché à la place du texte.
 *
 * @param texture       image du nom
 * @param text          nom représenté : si le boss porte un autre nom (étiquette), le texte normal revient
 * @param textureWidth  largeur de l'image, en pixels
 * @param textureHeight hauteur de l'image, en pixels
 * @param displayWidth  largeur affichée, en pixels d'interface
 */
public record HdBossBarTitle(Identifier texture, String text, int textureWidth, int textureHeight, int displayWidth) {
	/** Facteur entre pixels de texture et pixels d'interface. */
	public float scale() {
		return (float) displayWidth / textureWidth;
	}

	public int displayedHeight() {
		return Math.round(textureHeight * scale());
	}
}
