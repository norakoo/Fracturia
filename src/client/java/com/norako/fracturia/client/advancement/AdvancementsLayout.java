package com.norako.fracturia.client.advancement;

import com.norako.fracturia.client.advancement.ui.UiRect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

/**
 * Découpage de l'écran des avancements en zones, calculé à partir de la taille de l'écran
 * (en pixels d'interface). Aucune position n'est fixée en dur : tout suit la résolution
 * et l'échelle d'interface du joueur.
 *
 * @param header  en-tête (titre et sous-titre)
 * @param sidebar barre de navigation des catégories, à gauche
 * @param tree    zone interactive de l'arbre
 * @param info    zone d'informations et de progression, en bas de l'arbre
 * @param back    bouton Retour, sous la barre latérale
 */
public record AdvancementsLayout(UiRect header, UiRect sidebar, UiRect tree, UiRect info, UiRect back) {
	private static final int BACK_HEIGHT = 20;
	private static final int TAB_PADDING = 4;
	private static final int TAB_GAP = 3;
	private static final int TAB_MIN_HEIGHT = 20;
	private static final int TAB_MAX_HEIGHT = 34;

	public static AdvancementsLayout compute(int screenWidth, int screenHeight) {
		int margin = Mth.clamp(Math.round(Math.min(screenWidth, screenHeight) * 0.025f), 4, 14);
		int gap = Math.max(4, margin / 2 + 2);

		int headerHeight = screenHeight >= 300 ? 40 : 28;
		UiRect header = new UiRect(margin, margin, screenWidth - 2 * margin, headerHeight);

		int contentTop = header.bottom() + gap;
		int contentBottom = screenHeight - margin;

		int sidebarWidth = Mth.clamp(Math.round(screenWidth * 0.3f), 110, 200);
		UiRect back = new UiRect(margin, contentBottom - BACK_HEIGHT, Math.min(sidebarWidth, 90), BACK_HEIGHT);
		UiRect sidebar = new UiRect(margin, contentTop, sidebarWidth, back.y() - gap - contentTop);

		int treeX = sidebar.right() + gap;
		UiRect treeArea = new UiRect(treeX, contentTop, screenWidth - margin - treeX, contentBottom - contentTop);

		int infoHeight = Mth.clamp(Math.round(treeArea.height() * 0.2f), 40, 64);
		UiRect info = new UiRect(treeArea.x(), treeArea.bottom() - infoHeight, treeArea.width(), infoHeight);
		UiRect tree = new UiRect(treeArea.x(), treeArea.y(), treeArea.width(), treeArea.height() - infoHeight - gap);

		return new AdvancementsLayout(header, sidebar, tree, info, back);
	}

	/** Emplacements des onglets de catégorie dans la barre latérale, de haut en bas. */
	public List<UiRect> tabs(int count) {
		List<UiRect> rects = new ArrayList<>(count);
		if (count == 0) {
			return rects;
		}
		UiRect inner = sidebar.inset(TAB_PADDING);
		int height = Mth.clamp((inner.height() - TAB_GAP * (count - 1)) / count, TAB_MIN_HEIGHT, TAB_MAX_HEIGHT);
		for (int i = 0; i < count; i++) {
			rects.add(new UiRect(inner.x(), inner.y() + i * (height + TAB_GAP), inner.width(), height));
		}
		return rects;
	}
}
