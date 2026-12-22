package com.norako.fracturia.client.screen.advancement.category;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.screen.advancement.progress.ClientAdvancementCounts;
import com.norako.fracturia.network.payload.AdvancementCountsPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Les catégories du menu, dans l'ordre de la barre latérale.
 *
 * <p>Les sept catégories de base sont toujours présentes. Un arbre ajouté par un autre mod ou un
 * datapack apparaît automatiquement à la suite, avec le nom et l'icône de sa racine, pour qu'aucun
 * avancement ne disparaisse du menu.
 */
public final class AdvancementCategories {
	/** Racine des futurs avancements de Fracturia. Tant qu'elle n'existe pas, l'onglet est vide. */
	public static final Identifier FRACTURIA_ROOT = Fracturia.id("root");

	private static final List<AdvancementCategory> BASE = List.of(
		AdvancementCategory.translated("adventure", Identifier.withDefaultNamespace("adventure/root"), new ItemStack(Items.MAP)),
		AdvancementCategory.translated("story", Identifier.withDefaultNamespace("story/root"), new ItemStack(Items.GRASS_BLOCK)),
		AdvancementCategory.translated("husbandry", Identifier.withDefaultNamespace("husbandry/root"), new ItemStack(Items.HAY_BLOCK)),
		AdvancementCategory.translated("nether", Identifier.withDefaultNamespace("nether/root"), new ItemStack(Items.NETHER_BRICKS)),
		AdvancementCategory.translated("end", Identifier.withDefaultNamespace("end/root"), new ItemStack(Items.ENDER_EYE)),
		AdvancementCategory.translated("sift", Fracturia.id("sift/root"), siftIcon()),
		// Icône temporaire, en attendant le cristal violet de la DA.
		AdvancementCategory.translated("fracturia", FRACTURIA_ROOT, new ItemStack(Items.AMETHYST_CLUSTER))
	);

	private AdvancementCategories() {
	}

	/** La membrane du portail n'a pas d'objet : un objet quelconque en prend l'apparence. */
	private static ItemStack siftIcon() {
		ItemStack icon = new ItemStack(Items.PAPER);
		icon.set(DataComponents.ITEM_MODEL, Fracturia.id("sift_portal"));
		return icon;
	}

	/** Calcule l'état de toutes les catégories à partir des avancements reçus du serveur. */
	public static List<CategoryState> compute(ClientAdvancements advancements) {
		AdvancementTree tree = advancements.tree();
		Map<AdvancementHolder, AdvancementProgress> progress = advancements.progress();
		List<CategoryState> states = new ArrayList<>();
		Set<Identifier> known = new HashSet<>();

		for (AdvancementCategory category : BASE) {
			known.add(category.root());
			states.add(stateOf(category, tree.get(category.root()), progress));
		}
		for (AdvancementNode root : tree.roots()) {
			Identifier id = root.holder().id();
			if (known.contains(id) || root.advancement().display().isEmpty()) {
				continue;
			}
			DisplayInfo display = root.advancement().display().get();
			AdvancementCategory extra = new AdvancementCategory(id.toString(), id, display.icon().create(), display.title(), Component.empty());
			states.add(stateOf(extra, root, progress));
		}
		return states;
	}

	private static CategoryState stateOf(AdvancementCategory category, AdvancementNode root, Map<AdvancementHolder, AdvancementProgress> progress) {
		if (root == null) {
			return new CategoryState(category, null, 0, 0);
		}
		// Vraie progression envoyée par le serveur (avancements pas encore découverts compris).
		AdvancementCountsPayload.RootCount serverCount = ClientAdvancementCounts.get(category.root());
		if (serverCount != null) {
			return new CategoryState(category, root, serverCount.obtained(), serverCount.total());
		}
		// Sinon (serveur sans Fracturia) : seulement les avancements que Minecraft nous a montrés.
		int total = 0;
		int obtained = 0;
		Deque<AdvancementNode> pending = new ArrayDeque<>();
		pending.push(root);
		while (!pending.isEmpty()) {
			AdvancementNode node = pending.pop();
			if (node.advancement().display().isPresent()) {
				total++;
				AdvancementProgress nodeProgress = progress.get(node.holder());
				if (nodeProgress != null && nodeProgress.isDone()) {
					obtained++;
				}
			}
			for (AdvancementNode child : node.children()) {
				pending.push(child);
			}
		}
		return new CategoryState(category, root, obtained, total);
	}
}
