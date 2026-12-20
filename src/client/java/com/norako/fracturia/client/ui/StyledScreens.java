package com.norako.fracturia.client.ui;

import com.norako.fracturia.client.options.OptionsFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/**
 * Les écrans de Minecraft qui prennent l'habillage Fracturia sans être réécrits : menu Options et
 * choix et création du monde solo, serveurs multijoueur (liste, ajout, connexion rapide). Leurs widgets ({@link WidgetStyle}) et leurs listes changent d'apparence,
 * leur comportement reste celui de Minecraft. Ajouter ici les prochains écrans refaits.
 */
public final class StyledScreens {
	private StyledScreens() {
	}

	/** Vrai si l'écran affiché est un écran habillé par Fracturia. */
	public static boolean isShowing() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && (OptionsFrame.isShowing() || screen instanceof SelectWorldScreen || screen instanceof CreateWorldScreen
			|| screen instanceof JoinMultiplayerScreen
			|| screen instanceof ManageServerScreen || screen instanceof DirectJoinServerScreen);
	}

	/** Vrai si la liste appartient à l'écran habillé affiché (son fond et sa sélection sont alors les nôtres). */
	public static boolean ownsList(AbstractSelectionList<?> list) {
		Screen screen = Minecraft.getInstance().gui.screen();
		return isShowing() && screen.children().contains(list);
	}
}
