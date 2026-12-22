package com.norako.fracturia.client.screen.advancement.category;

import net.minecraft.advancements.AdvancementNode;

/**
 * Une catégorie avec les données actuelles du joueur.
 *
 * @param category  la catégorie
 * @param root      nœud racine de l'arbre, ou {@code null} si le joueur n'a reçu aucun avancement de cet arbre
 * @param obtained  nombre d'avancements obtenus dans l'arbre
 * @param total     nombre d'avancements visibles dans l'arbre
 */
public record CategoryState(AdvancementCategory category, AdvancementNode root, int obtained, int total) {
	public boolean isEmpty() {
		return root == null;
	}

	/** Progression entre 0 et 1 (0 si l'arbre est vide). */
	public float ratio() {
		return total == 0 ? 0.0f : (float) obtained / total;
	}
}
