package com.norako.fracturia.client.ui.background;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/**
 * Décor commun des menus de Fracturia : en monde, le jeu flouté sous un voile violet sombre ;
 * hors monde (menu principal), un ciel étoilé opaque. Les étoiles sont partagées entre les écrans
 * pour ne pas « sauter » quand on passe de l'un à l'autre.
 */
public final class MenuSky {
	private static final int SKY_TOP = 0x05030C;
	private static final int SKY_BOTTOM = 0x170A2C;
	private static final int VEIL_TOP = 0x07040F;
	private static final int VEIL_BOTTOM = 0x1A0D30;
	private static final StarField STARS = new StarField(0x0F7105L);
	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();

	private MenuSky() {
	}

	/**
	 * Voile violet seul, sans flou, pour les écrans de jeu qu'on ouvre souvent (inventaire) :
	 * le monde reste visible derrière, assombri aux couleurs de Fracturia.
	 */
	public static void extractVeil(GuiGraphicsExtractor graphics, int width, int height) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(0.55f, VEIL_TOP), ARGB.color(0.72f, VEIL_BOTTOM));
	}

	/** @param blur floute le jeu derrière l'écran (une seule fois par image) */
	public static void extract(GuiGraphicsExtractor graphics, int width, int height, Runnable blur) {
		float dt = CLOCK.tick();
		if (Minecraft.getInstance().level != null) {
			blur.run();
			graphics.fillGradient(0, 0, width, height, ARGB.color(0.6f, VEIL_TOP), ARGB.color(0.8f, VEIL_BOTTOM));
		} else {
			STARS.tick(dt);
			graphics.fillGradient(0, 0, width, height, ARGB.color(1.0f, SKY_TOP), ARGB.color(1.0f, SKY_BOTTOM));
			STARS.extract(graphics, new UiRect(0, 0, width, height), 1.0f);
		}
	}
}
