package com.norako.fracturia.client.hud.bossbar;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;

/**
 * Dessine une barre de boss HD : nom, fond, remplissage, dégâts différés, cadre, éclat du cristal et petite jauge.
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
	public static int height(BossBarAnimation animation, Font font) {
		return nameHeight(animation, font) + Math.round(animation.style().displayedHeight());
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

		if (hasTitle(animation)) {
			extractTitle(graphics, style.title(), centerX, top, alpha);
		} else {
			int nameColor = ARGB.color(Math.max(4, Math.round(alpha * 255)), style.nameColor());
			graphics.centeredText(font, animation.name(), centerX, top, nameColor);
		}

		float scale = style.scale();
		float left = centerX - style.displayedWidth() / 2.0f;
		float barTop = top + nameHeight(animation, font);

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

		// 0. Fond du canal.
		if (style.back() != null) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, style.back(), 0, 0, 0.0f, 0.0f, width, height, width, height, white);
		}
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
		// 5. Petite jauge, coupée par le haut.
		if (style.gauge() != null) {
			extractGauge(graphics, style, style.gauge(), animation, alpha);
		}

		pose.popMatrix();
	}

	private static void extractGauge(GuiGraphicsExtractor graphics, HdBossBarStyle style, HdBossBarStyle.Gauge gauge, BossBarAnimation animation, float alpha) {
		int width = style.textureWidth();
		int height = style.textureHeight();
		int cut = gauge.bottom() - Math.round(animation.gauge() * (gauge.bottom() - gauge.top()));
		graphics.blit(RenderPipelines.GUI_TEXTURED, gauge.empty(), 0, 0, 0.0f, 0.0f, width, height, width, height, ARGB.white(alpha));
		if (cut < gauge.bottom()) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, gauge.full(), 0, cut, 0.0f, cut, width, gauge.bottom() - cut, width, height, ARGB.white(alpha));
		}
		if (animation.gaugeFlash() > 0.0f) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, gauge.full(), 0, 0, 0.0f, 0.0f, width, height, width, height, ARGB.white(alpha * animation.gaugeFlash()));
		}
	}

	/** Le nom dessiné à la main ne sert que si le boss porte bien ce nom. */
	private static boolean hasTitle(BossBarAnimation animation) {
		HdBossBarTitle title = animation.style().title();
		return title != null && title.text().equals(animation.name().getString());
	}

	private static int nameHeight(BossBarAnimation animation, Font font) {
		return hasTitle(animation) ? animation.style().title().displayedHeight() : font.lineHeight + NAME_GAP;
	}

	private static void extractTitle(GuiGraphicsExtractor graphics, HdBossBarTitle title, int centerX, int top, float alpha) {
		int width = title.textureWidth();
		int height = title.textureHeight();
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(centerX - title.displayWidth() / 2.0f, top);
		pose.scale(title.scale(), title.scale());
		graphics.blit(RenderPipelines.GUI_TEXTURED, title.texture(), 0, 0, 0.0f, 0.0f, width, height, width, height, ARGB.white(alpha));
		pose.popMatrix();
	}

	/** Dessine la bande verticale [fromX, fromX + widthPx] d'une texture de la barre. */
	private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int fromX, int widthPx, HdBossBarStyle style, int color) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, fromX, 0, fromX, 0.0f, widthPx, style.textureHeight(),
			style.textureWidth(), style.textureHeight(), color);
	}
}
