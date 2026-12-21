package com.norako.fracturia.client.hud;

import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Textes du HUD façon Fracturia : titres (/title) soulignés d'un trait doré à gemme, sous-titres
 * sans rectangle noir, tableau des scores dans un panneau avec titre doré, fonds du chat, de la
 * liste des joueurs et des sous-titres sonores teintés de violet.
 */
public final class HudTexts {
	private static final int GOLD = 0xF3D68A;
	private static final int GOLD_LIGHT = 0xFFF0BE;
	private static final int CHAT_BACK = 0x120E26;
	private static final int TAB_SLOT = 0x8C6FE0;

	private static int headerTop;

	private HudTexts() {
	}

	/** Grand titre : texte avec ombre, puis un trait doré à gemme dessous (dessiné à l'échelle 1). */
	public static void title(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
		graphics.text(font, text, x, y, color, true);
		float alpha = ARGB.alpha(color) / 255.0f;
		if (alpha <= 0.02f) {
			return;
		}
		// Le titre est dessiné agrandi 4 fois autour du centre de l'écran : on revient à l'échelle 1.
		graphics.pose().pushMatrix();
		graphics.pose().scale(0.25f, 0.25f);
		int half = Math.max(24, Math.round(width * 4 * 0.42f));
		int lineY = (y + 9) * 4 + 3;
		int steps = 12;
		for (int i = 0; i < steps; i++) {
			float fade = 1.0f - i / (float) steps;
			int from = 4 + half * i / steps;
			int to = 4 + half * (i + 1) / steps;
			int c = ARGB.color(alpha * fade * 0.9f, GOLD);
			graphics.fill(from, lineY, to, lineY + 1, c);
			graphics.fill(-to, lineY, -from, lineY + 1, c);
		}
		// Gemme centrale en losange.
		graphics.fill(-1, lineY - 2, 1, lineY + 3, ARGB.color(alpha, GOLD));
		graphics.fill(-2, lineY - 1, 2, lineY + 2, ARGB.color(alpha, GOLD));
		graphics.fill(-1, lineY - 1, 1, lineY + 2, ARGB.color(alpha, GOLD_LIGHT));
		graphics.pose().popMatrix();
	}

	/** Sous-titre : texte avec ombre, sans rectangle noir. */
	public static void subtitle(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
		graphics.text(font, text, x, y, color, true);
	}

	/** Tableau des scores, 1er fond (bandeau du titre) : on retient seulement où il commence. */
	public static void scoreboardHeader(int y0) {
		headerTop = y0;
	}

	/** Tableau des scores, 2e fond (les lignes) : un seul panneau pour tout, trait doré sous le titre. */
	public static void scoreboardBody(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x0 - 3, headerTop - 3, x1 - x0 + 6, y1 - headerTop + 5);
		graphics.fill(x0 + 1, y0 - 1, x1 - 1, y0, ARGB.color(0.6f, GOLD));
	}

	/** Couleur du titre du tableau des scores. */
	public static int scoreboardTitleColor(int color) {
		return color == -1 ? ARGB.opaque(GOLD) : color;
	}

	/** Fond d'une ligne du chat : violet très sombre au lieu du noir, même transparence. */
	public static int chatBackground(float alpha) {
		return ARGB.color(alpha, CHAT_BACK);
	}

	/** Fonds de la liste des joueurs (Tab) : panneaux pour les blocs, violet clair pour les cases. */
	public static void tabFill(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		if (color == Integer.MIN_VALUE) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4);
		} else {
			graphics.fill(x0, y0, x1, y1, ARGB.color(ARGB.alpha(color), TAB_SLOT));
		}
	}

	/** Fond d'un sous-titre sonore : cartouche d'infobulle. */
	public static void subtitleBack(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		float alpha = Math.max(0.6f, ARGB.alpha(color) / 255.0f);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.TOOLTIP, x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, alpha);
	}
}
