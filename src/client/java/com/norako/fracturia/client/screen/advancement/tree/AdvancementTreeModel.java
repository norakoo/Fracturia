package com.norako.fracturia.client.screen.advancement.tree;

import com.norako.fracturia.client.screen.advancement.category.CategoryState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.util.Mth;

/**
 * L'arbre d'une catégorie, prêt à dessiner : positions, parents et états de chaque avancement.
 *
 * <p>Il est reconstruit seulement quand les avancements changent ou quand on change de catégorie,
 * jamais à chaque image. Les positions viennent du serveur (comme dans l'écran vanilla) :
 * une colonne fait {@value #COLUMN_WIDTH} pixels, une ligne {@value #ROW_HEIGHT}.
 */
public final class AdvancementTreeModel {
	public static final int COLUMN_WIDTH = 28;
	public static final int ROW_HEIGHT = 27;
	public static final AdvancementTreeModel EMPTY = new AdvancementTreeModel(List.of(), 0, 0, 0, 0);

	private final List<TreeNode> nodes;
	private final int minX;
	private final int minY;
	private final int maxX;
	private final int maxY;

	private AdvancementTreeModel(List<TreeNode> nodes, int minX, int minY, int maxX, int maxY) {
		this.nodes = nodes;
		this.minX = minX;
		this.minY = minY;
		this.maxX = maxX;
		this.maxY = maxY;
	}

	public static AdvancementTreeModel build(CategoryState category, Map<AdvancementHolder, AdvancementProgress> progress) {
		if (category.isEmpty()) {
			return EMPTY;
		}
		List<TreeNode> nodes = new ArrayList<>();
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;

		// Parcours en largeur : un parent est toujours traité avant ses enfants.
		// Un avancement sans affichage est sauté : ses enfants se rattachent au parent affiché le plus proche.
		Deque<Pending> pending = new ArrayDeque<>();
		pending.add(new Pending(category.root(), null));
		while (!pending.isEmpty()) {
			Pending current = pending.poll();
			AdvancementNode node = current.node();
			TreeNode shown = current.parent();
			if (node.advancement().display().isPresent()) {
				DisplayInfo display = node.advancement().display().get();
				AdvancementProgress nodeProgress = progress.get(node.holder());
				int x = Mth.floor(node.x() * COLUMN_WIDTH);
				int y = Mth.floor(node.y() * ROW_HEIGHT);
				shown = new TreeNode(node.holder(), display, display.icon().create(), x, y, current.parent(),
					stateOf(display, nodeProgress, current.parent()), nodeProgress);
				nodes.add(shown);
				minX = Math.min(minX, x);
				minY = Math.min(minY, y);
				maxX = Math.max(maxX, x + TreeNode.SIZE);
				maxY = Math.max(maxY, y + TreeNode.SIZE);
			}
			for (AdvancementNode child : node.children()) {
				pending.add(new Pending(child, shown));
			}
		}
		if (nodes.isEmpty()) {
			return EMPTY;
		}
		return new AdvancementTreeModel(Collections.unmodifiableList(nodes), minX, minY, maxX, maxY);
	}

	private static NodeState stateOf(DisplayInfo display, AdvancementProgress progress, TreeNode parent) {
		boolean obtained = progress != null && progress.isDone();
		if (obtained) {
			return NodeState.OBTAINED;
		}
		if (display.hidden()) {
			return NodeState.SECRET;
		}
		if (parent == null || parent.state() == NodeState.OBTAINED) {
			return NodeState.AVAILABLE;
		}
		return NodeState.LOCKED;
	}

	public List<TreeNode> nodes() {
		return nodes;
	}

	/**
	 * Le même avancement dans ce modèle (par identifiant), avec son état à jour ;
	 * {@code null} s'il n'y est pas ou si {@code previous} est {@code null}.
	 */
	public TreeNode find(TreeNode previous) {
		if (previous == null) {
			return null;
		}
		for (TreeNode node : nodes) {
			if (node.holder().id().equals(previous.holder().id())) {
				return node;
			}
		}
		return null;
	}

	public boolean isEmpty() {
		return nodes.isEmpty();
	}

	public int minX() {
		return minX;
	}

	public int minY() {
		return minY;
	}

	public int width() {
		return maxX - minX;
	}

	public int height() {
		return maxY - minY;
	}

	/** Avancement en attente de parcours, avec son parent affiché (peut être {@code null}). */
	private record Pending(AdvancementNode node, TreeNode parent) {
	}
}
