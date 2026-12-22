package com.norako.fracturia.client.ui;

import com.norako.fracturia.client.screen.death.FracturiaDeathScreen;
import com.norako.fracturia.client.screen.options.OptionsFrame;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.GenericWaitingScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/**
 * Les écrans de Minecraft qui prennent l'habillage Fracturia sans être réécrits : menu Options,
 * choix et création du monde solo, serveurs multijoueur, chargement et connexion ; les boutons de l'écran de mort. Leurs widgets
 * ({@link WidgetStyle}) et leurs listes changent d'apparence, leur comportement reste celui de
 * Minecraft. Ajouter ici les prochains écrans refaits.
 */
public final class StyledScreens {
	private StyledScreens() {
	}

	/** Vrai si l'écran affiché est un écran habillé par Fracturia. */
	public static boolean isShowing() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && (OptionsFrame.isShowing() || screen instanceof SelectWorldScreen || screen instanceof CreateWorldScreen
			|| screen instanceof JoinMultiplayerScreen || screen instanceof LevelLoadingScreen || screen instanceof GenericMessageScreen
			|| screen instanceof FracturiaDeathScreen || isSkyOnly(screen));
	}

	/**
	 * Écrans simples qui n'ont besoin que du ciel des menus derrière leurs textes et boutons :
	 * ajout d'un serveur, connexion rapide, connexion, déconnexion et attentes.
	 */
	public static boolean isSkyOnly(Screen screen) {
		return screen instanceof ManageServerScreen || screen instanceof DirectJoinServerScreen
			|| screen instanceof ConnectScreen || screen instanceof DisconnectedScreen
			|| screen instanceof GenericWaitingScreen || screen instanceof ProgressScreen;
	}

	/** Vrai si la liste appartient à l'écran habillé affiché (son fond et sa sélection sont alors les nôtres). */
	public static boolean ownsList(AbstractSelectionList<?> list) {
		Screen screen = Minecraft.getInstance().gui.screen();
		return isShowing() && screen.children().contains(list);
	}
}
