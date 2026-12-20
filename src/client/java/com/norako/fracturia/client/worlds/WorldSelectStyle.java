package com.norako.fracturia.client.worlds;

import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

/**
 * Décor de l'écran de choix du monde solo : le ciel des menus de Fracturia et un panneau derrière
 * la liste des mondes. L'écran lui-même reste celui de Minecraft.
 */
public final class WorldSelectStyle {
	/** Marge du panneau autour des cartes de mondes (la barre de défilement est à droite). */
	private static final int PANEL_MARGIN = 8;
	private static final int SCROLLBAR_SPACE = 10;

	private WorldSelectStyle() {
	}

	public static void extractBackground(Screen screen, GuiGraphicsExtractor graphics, Runnable blur) {
		MenuSky.extract(graphics, screen.width, screen.height, blur);
		for (GuiEventListener child : screen.children()) {
			if (child instanceof WorldSelectionList list) {
				int left = list.getRowLeft() - PANEL_MARGIN;
				int right = list.getRowRight() + SCROLLBAR_SPACE + PANEL_MARGIN;
				UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(left, list.getY() - 4, right - left, list.getHeight() + 8));
			}
		}
	}
}
