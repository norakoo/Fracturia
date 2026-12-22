package com.norako.fracturia.client.screen.advancement.tree;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.world.item.ItemStack;

/**
 * Un avancement placé dans l'arbre, avec ce qu'il faut pour le dessiner.
 *
 * @param holder   l'avancement
 * @param display  son affichage (titre, icône, type...)
 * @param icon     son icône, créée une seule fois
 * @param x        position horizontale dans l'arbre, en pixels d'interface
 * @param y        position verticale dans l'arbre, en pixels d'interface
 * @param parent   l'avancement parent affiché, ou {@code null} pour la racine
 * @param state    son état
 * @param progress sa progression, ou {@code null} si le serveur n'en a pas envoyé
 */
public record TreeNode(
	AdvancementHolder holder,
	DisplayInfo display,
	ItemStack icon,
	int x,
	int y,
	TreeNode parent,
	NodeState state,
	AdvancementProgress progress
) {
	/** Taille d'un cadre d'avancement, en pixels d'interface. */
	public static final int SIZE = 26;

	public int centerX() {
		return x + SIZE / 2;
	}

	public int centerY() {
		return y + SIZE / 2;
	}

	public boolean contains(double px, double py) {
		return px >= x && px < x + SIZE && py >= y && py < y + SIZE;
	}
}
