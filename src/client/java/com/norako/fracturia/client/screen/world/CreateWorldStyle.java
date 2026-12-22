package com.norako.fracturia.client.screen.world;

import com.norako.fracturia.client.mixin.screen.CreateWorldScreenAccessor;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.util.ARGB;

/**
 * Décor de l'écran « Créer un nouveau monde » : le ciel des menus de Fracturia, une fine ligne
 * sous les onglets et un panneau derrière les réglages de l'onglet ouvert. L'écran lui-même
 * (onglets, réglages, création du monde) reste celui de Minecraft.
 */
public final class CreateWorldStyle {
	/** Largeur du panneau : les réglages de Minecraft font au plus 310 pixels de large. */
	private static final int PANEL_WIDTH = 340;
	private static final int PANEL_MARGIN = 6;
	private static final int LINE_COLOR = 0x9C7BEA;

	private CreateWorldStyle() {
	}

	public static void extractBackground(CreateWorldScreen screen, GuiGraphicsExtractor graphics, Runnable blur) {
		MenuSky.extract(graphics, screen.width, screen.height, blur);
		HeaderAndFooterLayout layout = ((CreateWorldScreenAccessor) screen).fracturia$getLayout();
		int top = layout.getHeaderHeight();
		int bottom = screen.height - layout.getFooterHeight();
		// Ligne sous les onglets, qui s'efface vers les bords.
		int center = screen.width / 2;
		int half = Math.min(screen.width / 2 - 10, 200);
		for (int i = 0; i < half; i += 2) {
			float fade = 1.0f - i / (float) half;
			graphics.fill(center - i - 2, top - 1, center - i, top, ARGB.color(0.7f * fade, LINE_COLOR));
			graphics.fill(center + i, top - 1, center + i + 2, top, ARGB.color(0.7f * fade, LINE_COLOR));
		}
		int width = Math.min(PANEL_WIDTH, screen.width - PANEL_MARGIN * 2);
		UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(center - width / 2, top + PANEL_MARGIN, width, bottom - top - PANEL_MARGIN * 2));
	}
}
