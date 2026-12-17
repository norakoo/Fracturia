package com.norako.fracturia.client.advancement.background;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/**
 * Un plan d'arrière-plan, répété à l'horizontale et posé en bas de la zone de l'arbre.
 *
 * <p>La taille de la texture et sa taille d'affichage sont indépendantes : la DA peut fournir une
 * texture plus détaillée (par exemple 2 ou 4 fois plus grande) sans toucher au code, tant que le
 * rapport largeur / hauteur reste le même.
 *
 * @param texture       texture (hors atlas), dans {@code textures/gui/advancements/backgrounds/}
 * @param textureWidth  largeur réelle du fichier, en pixels
 * @param textureHeight hauteur réelle du fichier, en pixels
 * @param displayWidth  largeur affichée, en pixels d'interface
 * @param displayHeight hauteur affichée, en pixels d'interface
 * @param depth         part du mouvement de la caméra suivie par ce plan (0 = immobile, 1 = comme l'arbre)
 */
public record ParallaxLayer(Identifier texture, int textureWidth, int textureHeight, int displayWidth, int displayHeight, float depth) {
	/** Texture par défaut des visuels temporaires : 640 x 400, affichée en 320 x 200. */
	public static ParallaxLayer of(String category, String layer, float depth) {
		return new ParallaxLayer(Fracturia.id("textures/gui/advancements/backgrounds/" + category + "/" + layer + ".png"), 640, 400, 320, 200, depth);
	}
}
