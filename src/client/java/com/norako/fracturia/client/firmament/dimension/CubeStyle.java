package com.norako.fracturia.client.firmament.dimension;

import net.minecraft.resources.Identifier;

/**
 * Apparence d'une planète cubique : la texture du dessus et celle des côtés (des textures de bloc
 * de 16 pixels de large), avec leur teinte. {@code sideOverlay} est une seconde couche facultative
 * posée sur les côtés (par exemple l'herbe qui dépasse sur le côté d'un bloc d'herbe).
 *
 * @param topHeight  hauteur du fichier de la texture du dessus (plus de 16 si elle est animée : on prend la première image)
 * @param sideHeight hauteur du fichier de la texture des côtés
 */
public record CubeStyle(Identifier top, int topHeight, int topTint, Identifier side, int sideHeight, int sideTint, Identifier sideOverlay, int overlayTint) {
	/** Le même bloc sur toutes les faces, sans teinte. */
	public static CubeStyle uniform(String block, int fileHeight) {
		Identifier texture = block(block);
		return new CubeStyle(texture, fileHeight, 0xFFFFFF, texture, fileHeight, 0xFFFFFF, null, 0xFFFFFF);
	}

	/** Un dessus et des côtés différents, sans teinte. */
	public static CubeStyle of(String top, String side) {
		return new CubeStyle(block(top), 16, 0xFFFFFF, block(side), 16, 0xFFFFFF, null, 0xFFFFFF);
	}

	/** Texture de bloc de Minecraft, par exemple {@code grass_block_top}. */
	public static Identifier block(String name) {
		return Identifier.withDefaultNamespace("textures/block/" + name + ".png");
	}
}
