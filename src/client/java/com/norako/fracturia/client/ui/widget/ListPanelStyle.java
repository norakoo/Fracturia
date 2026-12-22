package com.norako.fracturia.client.ui.widget;

import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * Décor des écrans de Minecraft construits autour d'une liste (choix du monde solo, serveurs
 * multijoueur) : le ciel des menus de Fracturia et un panneau derrière la liste. L'écran lui-même
 * reste celui de Minecraft.
 */
public final class ListPanelStyle {
	/** Marge du panneau autour des cartes de la liste (la barre de défilement est à droite). */
	private static final int PANEL_MARGIN = 8;
	private static final int SCROLLBAR_SPACE = 10;

	private ListPanelStyle() {
	}

	public static void extractBackground(Screen screen, GuiGraphicsExtractor graphics, Runnable blur) {
		MenuSky.extract(graphics, screen.width, screen.height, blur);
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractSelectionList<?> list) {
				int left = list.getRowLeft() - PANEL_MARGIN;
				int right = list.getRowRight() + SCROLLBAR_SPACE + PANEL_MARGIN;
				UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(left, list.getY() - 4, right - left, list.getHeight() + 8));
			}
		}
	}
}
