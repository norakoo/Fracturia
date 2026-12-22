package com.norako.fracturia.client.hud.toast;

import com.norako.fracturia.Fracturia;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Notifications (en haut à droite) façon Fracturia : panneau violet sombre à liseré doré, titres
 * dorés et textes lilas. Notifications système, recettes débloquées, tutoriel et musique en cours.
 * L'annonce des progrès (AdvancementToast) n'est volontairement pas touchée : elle aura son propre style.
 */
public final class HudToasts {
	public static final Identifier TOAST = Fracturia.id("hud/toast");

	private static final int GOLD = 0xFFF3D68A;
	private static final int GOLD_DARK = 0xFFC9A24A;
	private static final int LILAC = 0xFFE4DEFA;
	private static final int TRACK = 0xFF3A2F66;

	private HudToasts() {
	}

	/** Le fond de la notification (sprites {@code minecraft:toast/...}), le reste passe tel quel. */
	public static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		boolean background = sprite.getNamespace().equals("minecraft")
			&& (sprite.getPath().equals("toast/system") || sprite.getPath().equals("toast/recipe")
				|| sprite.getPath().equals("toast/tutorial") || sprite.getPath().equals("toast/now_playing"));
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, background ? TOAST : sprite, x, y, width, height);
	}

	/** Couleurs de texte de Minecraft (pensées pour un fond beige) → couleurs lisibles sur notre fond. */
	public static int textColor(int color) {
		return switch (color) {
			case -256, -11534256 -> GOLD; // jaune (système), violet foncé (titres recette/tutoriel)
			case -16777216 -> LILAC;      // noir (descriptions)
			default -> color;
		};
	}

	/** Barre de progression du tutoriel : rail violet et remplissage doré. */
	public static int progressColor(int color) {
		return switch (color) {
			case -1 -> TRACK;
			case -16755456 -> GOLD;
			case -11206656 -> GOLD_DARK;
			default -> ARGB.opaque(color);
		};
	}
}
