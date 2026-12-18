package com.norako.fracturia.client.ui;

import com.norako.fracturia.Fracturia;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Sprites d'interface communs à tous les écrans de Fracturia.
 *
 * <p>Ce sont des sprites de l'atlas GUI ({@code textures/gui/sprites/ui/...}) : leur fichier
 * {@code .mcmeta} indique le découpage en neuf parties (nine-slice). Un cadre garde donc des
 * bordures nettes quelle que soit sa taille, sans jamais étirer les coins.
 */
public final class UiSprites {
	/** Panneau de fond (extensible). */
	public static final Identifier PANEL = sprite("panel");
	/** Bouton normal et survolé (extensibles). */
	public static final Identifier BUTTON = sprite("button");
	public static final Identifier BUTTON_HOVERED = sprite("button_hovered");
	/** Fond d'infobulle (extensible). */
	public static final Identifier TOOLTIP = sprite("tooltip");
	/** Barre de progression : fond, remplissage, remplissage à 100 % (extensibles, 5 px de haut). */
	public static final Identifier PROGRESS_BACK = sprite("progress_back");
	public static final Identifier PROGRESS_FILL = sprite("progress_fill");
	public static final Identifier PROGRESS_FILL_COMPLETE = sprite("progress_fill_complete");
	public static final int PROGRESS_HEIGHT = 5;
	/** Icônes de boutons (12 x 12 à l'écran, fichiers 48 x 48 dans {@code sprites/ui/icon/}). */
	public static final Identifier ICON_PLAY = sprite("icon/play");
	public static final Identifier ICON_MULTIPLAYER = sprite("icon/multiplayer");
	public static final Identifier ICON_OPTIONS = sprite("icon/options");
	public static final Identifier ICON_LANGUAGE = sprite("icon/language");
	public static final Identifier ICON_ACCESSIBILITY = sprite("icon/accessibility");
	public static final Identifier ICON_QUIT = sprite("icon/quit");

	private UiSprites() {
	}

	private static Identifier sprite(String name) {
		return Fracturia.id("ui/" + name);
	}

	/** Dessine un cadre extensible sur tout le rectangle. */
	public static void draw(GuiGraphicsExtractor graphics, Identifier sprite, UiRect rect) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, rect.x(), rect.y(), rect.width(), rect.height());
	}
}
