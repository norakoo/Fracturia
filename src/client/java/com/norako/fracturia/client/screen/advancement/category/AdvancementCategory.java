package com.norako.fracturia.client.screen.advancement.category;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Une catégorie de la barre latérale : un arbre d'avancements identifié par son avancement racine.
 *
 * @param key         clé unique (sert aussi à retenir la dernière catégorie ouverte)
 * @param root        identifiant de l'avancement racine de l'arbre
 * @param icon        icône affichée dans l'onglet
 * @param name        nom affiché
 * @param description courte description (peut être vide)
 */
public record AdvancementCategory(String key, Identifier root, ItemStack icon, Component name, Component description) {
	/** Catégorie dont les textes viennent des traductions {@code gui.fracturia.advancements.category.KEY}. */
	public static AdvancementCategory translated(String key, Identifier root, ItemStack icon) {
		String base = "gui.fracturia.advancements.category." + key;
		return new AdvancementCategory(key, root, icon, Component.translatable(base), Component.translatable(base + ".description"));
	}
}
