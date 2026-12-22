package com.norako.fracturia.client.screen.firmament.dimension;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/**
 * Apparence d'une planète cubique : une texture par face visible (dessus, côté gauche, côté droit).
 *
 * <p>Les textures d'une planète sont dans {@code textures/gui/firmament/planets/<planète>/} :
 * {@code top.png}, {@code left.png} et {@code right.png}, carrées, de {@code size} pixels de côté.
 * Les trois faces se raccordent sur les arêtes du cube : c'est un seul petit monde vu de l'espace.
 */
public record CubeStyle(Identifier top, Identifier left, Identifier right, int size) {
	public static final int DEFAULT_SIZE = 32;

	/** Les trois textures d'une planète, rangées dans son dossier. */
	public static CubeStyle planet(String key) {
		String folder = "textures/gui/firmament/planets/" + key + "/";
		return new CubeStyle(Fracturia.id(folder + "top.png"), Fracturia.id(folder + "left.png"), Fracturia.id(folder + "right.png"), DEFAULT_SIZE);
	}
}
