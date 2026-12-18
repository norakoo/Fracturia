package com.norako.fracturia.client.ui.background;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/**
 * Un plan d'arrière-plan, répété à l'horizontale et posé en bas de la zone de l'arbre.
 *
 * <p>La taille de la texture et sa taille d'affichage sont indépendantes : la DA peut fournir une
 * texture plus détaillée (par exemple 2 ou 4 fois plus grande) sans toucher au code, tant que le
 * rapport largeur / hauteur reste le même.
 *
 * @param texture       texture (hors atlas, donc PAS dans {@code textures/gui/sprites/})
 * @param textureWidth  largeur réelle du fichier, en pixels
 * @param textureHeight hauteur réelle du fichier, en pixels
 * @param displayWidth  largeur affichée, en pixels d'interface
 * @param displayHeight hauteur affichée, en pixels d'interface
 * @param depth         part du mouvement de la caméra suivie par ce plan (0 = immobile, 1 = comme l'arbre)
 */
public record ParallaxLayer(Identifier texture, int textureWidth, int textureHeight, int displayWidth, int displayHeight, float depth) {
	/**
	 * Plan au format standard : texture 640 x 400 affichée en 320 x 200.
	 *
	 * @param path chemin sous {@code textures/gui/}, sans « .png », par exemple {@code advancements/backgrounds/end/far}
	 */
	public static ParallaxLayer of(String path, float depth) {
		return new ParallaxLayer(Fracturia.id("textures/gui/" + path + ".png"), 640, 400, 320, 200, depth);
	}
}
