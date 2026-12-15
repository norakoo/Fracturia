package com.norako.fracturia.client.advancement.ui;

import com.norako.fracturia.Fracturia;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Sprites d'interface du menu des avancements.
 *
 * <p>Ce sont des sprites de l'atlas GUI ({@code textures/gui/sprites/advancements/...}) : leur
 * fichier {@code .mcmeta} indique le découpage en neuf parties (nine-slice). Un cadre garde donc
 * des bordures nettes quelle que soit sa taille, sans jamais étirer les coins.
 */
public final class FracturiaUiSprites {
	public static final Identifier PANEL = sprite("panel");
	public static final Identifier BUTTON = sprite("button");
	public static final Identifier BUTTON_HOVERED = sprite("button_hovered");

	private FracturiaUiSprites() {
	}

	private static Identifier sprite(String name) {
		return Fracturia.id("advancements/" + name);
	}

	/** Dessine un cadre extensible sur tout le rectangle. */
	public static void draw(GuiGraphicsExtractor graphics, Identifier sprite, UiRect rect) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, rect.x(), rect.y(), rect.width(), rect.height());
	}
}
