package com.norako.fracturia.client.screen.title;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/**
 * Les visuels de la version actuelle de Fracturia, affichés sur le menu principal : le logo
 * et l'illustration du boss de la version (Arkonie pour la 1.0).
 *
 * <p>Ce sont des textures hors atlas, avec un {@code .mcmeta} {@code "blur": true} : elles sont
 * lissées quand le jeu les réduit, au lieu d'être pixelisées. À chaque nouvelle version, il suffit
 * de changer les fichiers (et leurs tailles ici).
 *
 * @param texture chemin de la texture
 * @param width   largeur réelle du fichier, en pixels
 * @param height  hauteur réelle du fichier, en pixels
 */
public record VersionArt(Identifier texture, int width, int height) {
	/** Logo « Fracturia 1.0 – Rise of Arkonie ». */
	public static final VersionArt LOGO = new VersionArt(Fracturia.id("textures/gui/title/logo.png"), 1024, 281);
	/** Illustration du boss de la version. TEMPORAIRE : tirée de la maquette, à remplacer par l'officielle. */
	public static final VersionArt BOSS = new VersionArt(Fracturia.id("textures/gui/title/boss/arkonie.png"), 1672, 941);

	/** Rapport largeur / hauteur. */
	public float aspect() {
		return width / (float) height;
	}
}
