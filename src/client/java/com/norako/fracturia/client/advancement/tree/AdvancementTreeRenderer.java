package com.norako.fracturia.client.advancement.tree;

import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Dessine un arbre d'avancements : d'abord les liens, puis les cadres et les icônes.
 * Les coordonnées de l'arbre sont décalées de {@code originX, originY} (pixels d'interface).
 */
public final class AdvancementTreeRenderer {
	private static final int LINE_OUTLINE = 0xFF07060E;
	private static final int LINE_ACTIVE = 0xFFC9A24A;
	private static final int LINE_INACTIVE = 0xFF4A4560;
	private static final int LOCKED_ICON_SHADE = 0x99120F20;
	private static final int SECRET_MARK_COLOR = 0xFFB49CFF;
	private static final int GLOW_SIZE = 40;

	private AdvancementTreeRenderer() {
	}

	/**
	 * @param hovered avancement survolé (ou {@code null})
	 * @param lift    décalage vers le haut de l'avancement survolé, entre 0 et 1
	 */
	public static void extract(GuiGraphicsExtractor graphics, Font font, AdvancementTreeModel model, int originX, int originY,
							   TreeNode hovered, float lift) {
		// Liens : un contour sombre pour tous, puis les liens gris, puis les liens dorés par-dessus,
		// pour que les croisements restent propres et que le chemin accompli reste continu.
		for (TreeNode node : model.nodes()) {
			if (node.parent() != null) {
				extractLink(graphics, node, originX, originY, true);
			}
		}
		for (int pass = 0; pass < 2; pass++) {
			boolean activePass = pass == 1;
			for (TreeNode node : model.nodes()) {
				if (node.parent() != null && isActive(node) == activePass) {
					extractLink(graphics, node, originX, originY, false);
				}
			}
		}
		for (TreeNode node : model.nodes()) {
			int offset = node == hovered ? Math.round(lift * 2.0f) : 0;
			extractNode(graphics, font, node, originX + node.x(), originY + node.y() - offset);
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
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FracturiaUiSprites.NODE_GLOW, x - glowOffset, y - glowOffset, GLOW_SIZE, GLOW_SIZE);
		}
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FracturiaUiSprites.nodeFrame(node.display().type(), state), x, y, TreeNode.SIZE, TreeNode.SIZE);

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
