package com.norako.fracturia.client.hud;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Barre d'expérience et niveau façon Fracturia : barre violette qui se remplit en douceur, éclat
 * doré quand on passe un niveau, et chiffre du niveau en or cerclé de violet sombre.
 */
public final class ExperienceStyle {
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;
	private static final float FILL_SPEED = 8.0f;
	/** Durée de l'éclat doré d'un passage de niveau, en secondes. */
	private static final float LEVEL_UP_FLASH = 1.2f;

	private static final int GOLD = 0xFFF3D68A;
	private static final int GOLD_LIGHT = 0xFFFFF0BE;
	private static final int OUTLINE = 0xFF1A1533;
	private static final int GLEAM = 0xFFF1EDFF;

	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static float shown = -1.0f;
	private static int lastLevel = -1;
	private static float flash;

	private ExperienceStyle() {
	}

	/** Remplace {@code ExperienceBar.extractBackground}. */
	public static void extractBar(GuiGraphicsExtractor graphics, LocalPlayer player, int left, int top) {
		float dt = CLOCK.tick();
		float target = player.experienceProgress;
		int level = player.experienceLevel;

		if (shown < 0.0f || lastLevel < 0) {
			shown = target;
		} else if (level > lastLevel) {
			// Niveau gagné : la barre file au bout puis repart de zéro, avec un éclat doré.
			shown = 0.0f;
			flash = LEVEL_UP_FLASH;
		} else if (level < lastLevel) {
			// Niveaux dépensés (enchantement, enclume) : on saute directement.
			shown = target;
		}
		lastLevel = level;
		shown = UiAnimation.approach(shown, target, FILL_SPEED, dt);
		if (Math.abs(shown - target) < 0.001f) {
			shown = target;
		}
		flash = Math.max(0.0f, flash - dt);

		if (player.getXpNeededForNextLevel() <= 0) {
			return;
		}
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PROGRESS_BACK, left, top, WIDTH, HEIGHT);
		int inner = WIDTH - 2;
		int filled = Math.round(inner * shown);
		if (filled > 0) {
			graphics.enableScissor(left, top, left + 1 + filled, top + HEIGHT);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PROGRESS_FILL, left, top, WIDTH, HEIGHT);
			graphics.disableScissor();
			// Petite lueur au bout du remplissage.
			if (filled < inner) {
				graphics.fill(left + filled, top + 1, left + filled + 1, top + HEIGHT - 1, ARGB.multiplyAlpha(GLEAM, 0.8f));
			}
		}
		if (flash > 0.0f) {
			float a = flash / LEVEL_UP_FLASH;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PROGRESS_FILL_COMPLETE, left, top, WIDTH, HEIGHT, a * a);
		}
	}

	/** Remplace {@code ContextualBar.extractExperienceLevel} : chiffre doré, contour violet sombre. */
	public static void extractLevel(GuiGraphicsExtractor graphics, Font font, int level) {
		Component str = Component.translatable("gui.experience.level", level);
		int x = (graphics.guiWidth() - font.width(str)) / 2;
		int y = graphics.guiHeight() - 24 - 9 - 2;
		graphics.text(font, str, x + 1, y, OUTLINE, false);
		graphics.text(font, str, x - 1, y, OUTLINE, false);
		graphics.text(font, str, x, y + 1, OUTLINE, false);
		graphics.text(font, str, x, y - 1, OUTLINE, false);
		float a = flash / LEVEL_UP_FLASH;
		graphics.text(font, str, x, y, a > 0.0f ? ARGB.srgbLerp(a, GOLD, GOLD_LIGHT) : GOLD, false);
	}
}
