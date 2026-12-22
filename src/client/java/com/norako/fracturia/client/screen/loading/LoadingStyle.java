package com.norako.fracturia.client.screen.loading;

import com.norako.fracturia.client.screen.title.VersionArt;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.widget.AnimatedProgressBar;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingDotsText;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/**
 * Écran de chargement du monde aux couleurs de Fracturia : logo de la version qui flotte, séparateur
 * à gemme, texte, barre de progression dorée et pourcentage. Le décor (ciel ou portail) est dessiné
 * à part, avant.
 */
public final class LoadingStyle {
	private static final int LOGO_MAX_WIDTH = 220;
	private static final int BAR_WIDTH = 180;
	private static final int BAR_HEIGHT = 5;
	private static final int TEXT_COLOR = 0xFFE6E1F5;
	private static final int SUBTEXT_COLOR = 0xFF9C95BA;
	private static final int LINE_COLOR = 0x9C7BEA;
	private static final int GEM_COLOR = 0xFFE4D8FF;
	private static final int GEM_CORE_COLOR = 0xFFB08CFF;
	private static final float LOGO_FLOAT = 1.5f;
	private static final float LOGO_FLOAT_SPEED = 1.3f;

	private static final AnimatedProgressBar BAR = new AnimatedProgressBar();
	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static float time;

	private LoadingStyle() {
	}

	/**
	 * @param progress avancement entre 0 et 1, ou une valeur négative si le jeu ne le connaît pas encore
	 * @param showLogo faux pendant un voyage par portail (le portail reste le décor, sans logo)
	 */
	public static void extract(GuiGraphicsExtractor graphics, Font font, int width, int height, Component text, float progress, boolean showLogo) {
		float dt = CLOCK.tick();
		time += dt;
		boolean known = progress >= 0.0f;
		if (known) {
			if (progress < BAR.shown() - 0.05f) {
				BAR.snapTo(progress);
			}
			BAR.setTarget(progress);
			BAR.tick(dt);
		} else {
			BAR.snapTo(0.0f);
		}

		int logoWidth = Math.min(LOGO_MAX_WIDTH, Math.round(width * 0.45f));
		int logoHeight = showLogo ? Math.round(logoWidth / VersionArt.LOGO.aspect()) : 0;
		int blockHeight = (showLogo ? logoHeight + 14 : 0) + 9 + 8 + BAR_HEIGHT + 4 + 9;
		int center = width / 2;
		int y = (height - blockHeight) / 2;

		if (showLogo) {
			extractLogo(graphics, center - logoWidth / 2, y, logoWidth, logoHeight);
			y += logoHeight + 6;
			extractDivider(graphics, center, y, BAR_WIDTH / 2 + 10);
			y += 8;
		}
		graphics.centeredText(font, text, center, y, TEXT_COLOR);
		y += 9 + 8;
		if (known) {
			BAR.extract(graphics, center - BAR_WIDTH / 2, y, BAR_WIDTH, BAR_HEIGHT);
			y += BAR_HEIGHT + 4;
			graphics.centeredText(font, Component.literal(Math.round(BAR.shown() * 100.0f) + " %"), center, y, SUBTEXT_COLOR);
		} else {
			graphics.centeredText(font, Component.literal(LoadingDotsText.get(Util.getMillis())), center, y, SUBTEXT_COLOR);
		}
	}

	private static void extractLogo(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		VersionArt logo = VersionArt.LOGO;
		float floatY = LOGO_FLOAT * Mth.sin(time * LOGO_FLOAT_SPEED);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y + floatY);
		pose.scale(width / (float) logo.width(), height / (float) logo.height());
		graphics.blit(RenderPipelines.GUI_TEXTURED, logo.texture(), 0, 0, 0.0f, 0.0f, logo.width(), logo.height(), logo.width(), logo.height(), logo.width(), logo.height());
		pose.popMatrix();
	}

	/** Séparateur orné comme au menu principal : une ligne qui s'efface vers les bords et une gemme qui pulse. */
	private static void extractDivider(GuiGraphicsExtractor graphics, int center, int y, int halfWidth) {
		for (int dx = 6; dx < halfWidth; dx += 2) {
			int color = ARGB.color(0.85f * (1.0f - dx / (float) halfWidth), LINE_COLOR);
			graphics.fill(center + dx, y, center + dx + 2, y + 1, color);
			graphics.fill(center - dx - 2, y, center - dx, y + 1, color);
		}
		float pulse = 0.75f + 0.25f * Mth.sin(time * 2.0f);
		for (int i = -3; i <= 3; i++) {
			int half = 3 - Math.abs(i);
			graphics.fill(center - half, y + i, center + half + 1, y + i + 1, GEM_COLOR);
		}
		graphics.fill(center - 1, y - 1, center + 2, y + 2, ARGB.color(pulse, GEM_CORE_COLOR));
	}
}
