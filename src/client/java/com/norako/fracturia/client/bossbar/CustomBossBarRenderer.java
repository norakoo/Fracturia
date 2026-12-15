package com.norako.fracturia.client.bossbar;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Dessine une barre de boss personnalisée à la place de la barre vanilla.
 *
 * <p>Pour un style {@code fracturia:exemple}, les textures sont :
 * <ul>
 *   <li>{@code assets/fracturia/textures/gui/sprites/boss_bar/exemple_background.png} : le fond (182 x 5 pixels)</li>
 *   <li>{@code assets/fracturia/textures/gui/sprites/boss_bar/exemple_progress.png} : la jauge pleine (182 x 5 pixels)</li>
 * </ul>
 * La jauge est coupée selon la vie restante, de gauche à droite.
 */
public final class CustomBossBarRenderer {
	public static final int WIDTH = 182;
	public static final int HEIGHT = 5;

	private CustomBossBarRenderer() {
	}

	public static void extract(GuiGraphicsExtractor graphics, int x, int y, float progress, Identifier style) {
		Identifier background = sprite(style, "background");
		Identifier filled = sprite(style, "progress");
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, background, x, y, WIDTH, HEIGHT);
		int filledWidth = Mth.lerpDiscrete(progress, 0, WIDTH);
		if (filledWidth > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, filled, WIDTH, HEIGHT, 0, 0, x, y, filledWidth, HEIGHT);
		}
	}

	private static Identifier sprite(Identifier style, String part) {
		return Identifier.fromNamespaceAndPath(style.getNamespace(), "boss_bar/" + style.getPath() + "_" + part);
	}
}
