package com.norako.fracturia.client.screen.advancement.tree;

import com.norako.fracturia.client.screen.advancement.ui.AdvancementSprites;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Dessine un arbre d'avancements : d'abord les liens, puis les cadres et les icônes.
 * Les coordonnées de l'arbre sont décalées de {@code originX, originY} (pixels d'interface).
 * Seuls les éléments qui touchent la partie visible sont dessinés (culling).
 */
public final class AdvancementTreeRenderer {
	private static final int LINE_OUTLINE = 0xFF07060E;
	private static final int LINE_ACTIVE = 0xFFC9A24A;
	private static final int LINE_INACTIVE = 0xFF4A4560;
	private static final int LOCKED_ICON_SHADE = 0x99120F20;
	private static final int SECRET_MARK_COLOR = 0xFFB49CFF;
	private static final int GLOW_SIZE = 40;
	/** Débord maximal d'un avancement autour de son cadre (halo compris). */
	private static final int NODE_OVERFLOW = (GLOW_SIZE - TreeNode.SIZE) / 2 + 2;

	private AdvancementTreeRenderer() {
	}

	/**
	 * @param hovered  avancement survolé (ou {@code null})
	 * @param selected avancement sélectionné (ou {@code null}), entouré de coins dorés
	 * @param selectionExpand écart supplémentaire des coins dorés, en pixels (animation de sélection)
	 * @param lift    décalage vers le haut de l'avancement survolé, entre 0 et 1
	 * @param visible partie visible de l'arbre (gauche, haut, droite, bas), en pixels d'arbre
	 */
	public static void extract(GuiGraphicsExtractor graphics, Font font, AdvancementTreeModel model, int originX, int originY,
							   TreeNode hovered, float lift, TreeNode selected, int selectionExpand, float[] visible) {
		// Boucles par indice : aucun itérateur créé à chaque image.
		List<TreeNode> nodes = model.nodes();
		// Liens : un contour sombre pour tous, puis les liens gris, puis les liens dorés par-dessus,
		// pour que les croisements restent propres et que le chemin accompli reste continu.
		for (int i = 0; i < nodes.size(); i++) {
			TreeNode node = nodes.get(i);
			if (node.parent() != null && isLinkVisible(node, visible)) {
				extractLink(graphics, node, originX, originY, true);
			}
		}
		for (int pass = 0; pass < 2; pass++) {
			boolean activePass = pass == 1;
			for (int i = 0; i < nodes.size(); i++) {
				TreeNode node = nodes.get(i);
				if (node.parent() != null && isActive(node) == activePass && isLinkVisible(node, visible)) {
					extractLink(graphics, node, originX, originY, false);
				}
			}
		}
		for (int i = 0; i < nodes.size(); i++) {
			TreeNode node = nodes.get(i);
			if (!isNodeVisible(node, visible)) {
				continue;
			}
			int offset = node == hovered ? Math.round(lift * 2.0f) : 0;
			extractNode(graphics, font, node, originX + node.x(), originY + node.y() - offset);
			if (node == selected) {
				int margin = (AdvancementSprites.NODE_SELECTION_SIZE - TreeNode.SIZE) / 2 + selectionExpand;
				int size = TreeNode.SIZE + 2 * margin;
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.NODE_SELECTION,
					originX + node.x() - margin, originY + node.y() - offset - margin, size, size);
			}
		}
	}

	/** Lien en équerre, comme en vanilla : du bord droit du parent au bord gauche de l'enfant. */
	private static void extractLink(GuiGraphicsExtractor graphics, TreeNode child, int originX, int originY, boolean outline) {
		TreeNode parent = child.parent();
		int startX = originX + parent.x() + TreeNode.SIZE;
		int startY = originY + parent.centerY();
		int endX = originX + child.x();
		int endY = originY + child.centerY();
		int midX = startX + Math.max(0, (endX - startX) / 2);
		int color = isActive(child) ? LINE_ACTIVE : LINE_INACTIVE;

		segment(graphics, startX, startY, midX, startY, outline, color);
		segment(graphics, midX, startY, midX, endY, outline, color);
		segment(graphics, midX, endY, endX, endY, outline, color);
	}

	private static boolean isNodeVisible(TreeNode node, float[] visible) {
		return overlaps(node.x() - NODE_OVERFLOW, node.y() - NODE_OVERFLOW,
			node.x() + TreeNode.SIZE + NODE_OVERFLOW, node.y() + TreeNode.SIZE + NODE_OVERFLOW, visible);
	}

	private static boolean isLinkVisible(TreeNode child, float[] visible) {
		TreeNode parent = child.parent();
		int left = Math.min(parent.x() + TreeNode.SIZE, child.x()) - 2;
		int right = Math.max(parent.x() + TreeNode.SIZE, child.x()) + 2;
		int top = Math.min(parent.centerY(), child.centerY()) - 2;
		int bottom = Math.max(parent.centerY(), child.centerY()) + 2;
		return overlaps(left, top, right, bottom, visible);
	}

	private static boolean overlaps(float left, float top, float right, float bottom, float[] visible) {
		return right >= visible[0] && left <= visible[2] && bottom >= visible[1] && top <= visible[3];
	}

	/** Un lien est doré quand l'avancement et son parent sont tous deux obtenus. */
	private static boolean isActive(TreeNode child) {
		return child.state() == NodeState.OBTAINED && child.parent().state() == NodeState.OBTAINED;
	}

	/** Segment horizontal ou vertical d'un pixel, avec un contour d'un pixel autour. */
	private static void segment(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, boolean outline, int color) {
		int left = Math.min(x1, x2);
		int right = Math.max(x1, x2) + 1;
		int top = Math.min(y1, y2);
		int bottom = Math.max(y1, y2) + 1;
		if (outline) {
			graphics.fill(left - 1, top - 1, right + 1, bottom + 1, LINE_OUTLINE);
		} else {
			graphics.fill(left, top, right, bottom, color);
		}
	}

	private static void extractNode(GuiGraphicsExtractor graphics, Font font, TreeNode node, int x, int y) {
		NodeState state = node.state();
		if (state == NodeState.OBTAINED) {
			int glowOffset = (GLOW_SIZE - TreeNode.SIZE) / 2;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.NODE_GLOW, x - glowOffset, y - glowOffset, GLOW_SIZE, GLOW_SIZE);
		}
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.nodeFrame(node.display().type(), state), x, y, TreeNode.SIZE, TreeNode.SIZE);

		if (state == NodeState.SECRET) {
			graphics.centeredText(font, "?", x + TreeNode.SIZE / 2, y + (TreeNode.SIZE - font.lineHeight) / 2 + 1, SECRET_MARK_COLOR);
			return;
		}
		graphics.item(node.icon(), x + 5, y + 5);
		if (state == NodeState.LOCKED) {
			graphics.fill(x + 5, y + 5, x + 21, y + 21, LOCKED_ICON_SHADE);
		}
	}
}
