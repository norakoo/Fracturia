package com.norako.fracturia.client.hud.bossbar;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;

/**
 * Dessine une barre de boss HD : nom, remplissage, dégâts différés, cadre et éclat du cristal.
 *
 * <p>Les textures sont dessinées à leur résolution d'origine dans un repère réduit à l'échelle
 * de l'interface : la barre garde ses proportions et sa finesse à toutes les échelles d'interface.
 */
public final class HdBossBarRenderer {
	/** Espace entre le nom et le haut des ornements, en pixels d'interface. */
	private static final int NAME_GAP = 2;

	private HdBossBarRenderer() {
	}

	/** Hauteur totale occupée par une barre (nom compris), en pixels d'interface. */
	public static int height(HdBossBarStyle style, Font font) {
		return font.lineHeight + NAME_GAP + Math.round(style.displayedHeight());
	}

	/**
	 * Dessine la barre centrée horizontalement en {@code centerX}, à partir de {@code top}.
	 */
	public static void extract(GuiGraphicsExtractor graphics, Font font, int centerX, int top, BossBarAnimation animation) {
		HdBossBarStyle style = animation.style();
		float alpha = animation.appear();
		if (alpha <= 0.0f) {
			return;
		}

		int nameColor = ARGB.color(Math.max(4, Math.round(alpha * 255)), style.nameColor());
		graphics.centeredText(font, animation.name(), centerX, top, nameColor);

		float scale = style.scale();
		float left = centerX - style.displayedWidth() / 2.0f;
		float barTop = top + font.lineHeight + NAME_GAP;

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(left, barTop);
		pose.scale(scale, scale);

		int width = style.textureWidth();
		int height = style.textureHeight();
		int span = style.fillRight() - style.fillLeft();
		int shownX = style.fillLeft() + Math.round(animation.shown() * span);
		int trailX = style.fillLeft() + Math.round(animation.trail() * span);
		int white = ARGB.white(alpha);

		// 1. Remplissage : la vie restante, coupée à droite.
		if (shownX > 0) {
			blit(graphics, style.fill(), 0, shownX, style, white);
		}
		// 2. Dégâts différés : la partie perdue récemment, en plus pâle.
		if (trailX > shownX) {
			blit(graphics, style.fill(), shownX, trailX - shownX, style, ARGB.multiplyAlpha(style.trailColor(), alpha));
		}
		// 3. Cadre et ornements, toujours entiers.
		graphics.blit(RenderPipelines.GUI_TEXTURED, style.frame(), 0, 0, 0.0f, 0.0f, width, height, width, height, white);
		// 4. Éclat du cristal qui pulse.
		if (style.glow() != null) {
			int glow = ARGB.white(alpha * (0.35f + 0.65f * animation.pulse()));
			graphics.blit(RenderPipelines.GUI_TEXTURED, style.glow(), 0, 0, 0.0f, 0.0f, width, height, width, height, glow);
		}

		pose.popMatrix();
	}

	/** Dessine la bande verticale [fromX, fromX + widthPx] d'une texture de la barre. */
	private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int fromX, int widthPx, HdBossBarStyle style, int color) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, fromX, 0, fromX, 0.0f, widthPx, style.textureHeight(),
			style.textureWidth(), style.textureHeight(), color);
	}
}
