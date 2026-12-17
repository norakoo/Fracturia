package com.norako.fracturia.client.advancement.info;

import com.norako.fracturia.client.advancement.tree.NodeState;
import com.norako.fracturia.client.advancement.tree.TreeNode;
import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import com.norako.fracturia.client.advancement.ui.UiAnimation;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

/**
 * Infobulle d'un avancement survolé : icône, nom, type et état, description, progression.
 *
 * <p>Elle apparaît en fondu, suit le curseur sans jamais sortir de l'écran, et ses lignes de
 * texte sont calculées une seule fois par avancement survolé (pas à chaque image).
 */
public final class AdvancementTooltip {
	private static final int PADDING = 6;
	private static final int MIN_TEXT_WIDTH = 110;
	private static final int MAX_TEXT_WIDTH = 170;
	/** Écart entre l'avancement survolé et l'infobulle. */
	private static final int GAP = 4;
	private static final int TITLE_COLOR = 0xFFF1EDFF;
	private static final int DESCRIPTION_COLOR = 0xFFB3ADCC;
	private static final int BAR_BACK = 0xFF2A2350;
	private static final int BAR_FILL = 0xFF8C6FE0;
	private static final float FADE_SPEED = 16.0f;

	private TreeNode node;
	private float alpha;
	private int textWidth;
	private Component title;
	private Component subtitle;
	private List<FormattedCharSequence> description = List.of();
	private Component progress;

	/** À appeler à chaque image avec l'avancement survolé (ou {@code null}). */
	public void update(Font font, TreeNode hovered, float dt) {
		if (hovered != null && (node == null || !hovered.holder().id().equals(node.holder().id()) || hovered.state() != node.state())) {
			boolean switching = node != null;
			node = hovered;
			layout(font);
			if (!switching) {
				alpha = 0.0f;
			}
		}
		alpha = UiAnimation.approach(alpha, hovered != null ? 1.0f : 0.0f, FADE_SPEED, dt);
		if (hovered == null && alpha < 0.02f) {
			node = null;
		}
	}

	private void layout(Font font) {
		title = AdvancementTexts.title(node);
		subtitle = AdvancementTexts.typeAndState(node);
		progress = AdvancementTexts.progressText(node);
		int headerWidth = Math.max(font.width(title), font.width(subtitle)) + 16 + PADDING;
		textWidth = Math.max(MIN_TEXT_WIDTH, Math.min(MAX_TEXT_WIDTH, headerWidth));
		description = font.split(AdvancementTexts.description(node), textWidth);
	}

	/**
	 * Dessine l'infobulle à côté de l'avancement (à droite, ou à gauche s'il n'y a pas la place),
	 * pour ne jamais cacher son icône.
	 *
	 * @param anchorLeft   bord gauche de l'avancement à l'écran
	 * @param anchorTop    bord haut de l'avancement à l'écran
	 * @param anchorRight  bord droit de l'avancement à l'écran
	 */
	public void extract(GuiGraphicsExtractor graphics, Font font, int anchorLeft, int anchorTop, int anchorRight, int screenWidth, int screenHeight) {
		if (node == null || alpha <= 0.02f) {
			return;
		}
		int lineHeight = font.lineHeight + 1;
		int height = PADDING + 18 + 4 + description.size() * lineHeight + (progress != null ? lineHeight + 4 : 0) + PADDING - 1;
		int width = textWidth + PADDING * 2;

		int x = anchorRight + GAP;
		int y = anchorTop;
		if (x + width > screenWidth - 4) {
			x = anchorLeft - GAP - width;
		}
		x = Math.max(4, x);
		y = Math.max(4, Math.min(y, screenHeight - height - 4));

		graphics.nextStratum();
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FracturiaUiSprites.TOOLTIP, x, y, width, height, alpha);
		int textAlpha = Math.max(4, Math.round(alpha * 255));

		int cx = x + PADDING;
		int cy = y + PADDING;
		if (node.state() == NodeState.SECRET) {
			graphics.centeredText(font, "?", cx + 8, cy + 4, ARGB.color(textAlpha, AdvancementTexts.SECRET_COLOR));
		} else if (alpha > 0.5f) {
			graphics.item(node.icon(), cx, cy);
		}
		graphics.text(font, title, cx + 20, cy, ARGB.color(textAlpha, TITLE_COLOR), true);
		graphics.text(font, subtitle, cx + 20, cy + font.lineHeight + 1, ARGB.white(alpha), false);
		cy += 18 + 4;
		for (FormattedCharSequence line : description) {
			graphics.text(font, line, cx, cy, ARGB.color(textAlpha, DESCRIPTION_COLOR), false);
			cy += lineHeight;
		}
		if (progress != null) {
			cy += 2;
			int progressWidth = font.width(progress);
			int barWidth = textWidth - progressWidth - 6;
			int barY = cy + font.lineHeight / 2 - 1;
			graphics.fill(cx, barY, cx + barWidth, barY + 3, ARGB.multiplyAlpha(BAR_BACK, alpha));
			int filled = Math.round(barWidth * AdvancementTexts.progressRatio(node));
			if (filled > 0) {
				graphics.fill(cx, barY, cx + filled, barY + 3, ARGB.multiplyAlpha(BAR_FILL, alpha));
			}
			graphics.text(font, progress, cx + barWidth + 6, cy, ARGB.color(textAlpha, TITLE_COLOR), false);
		}
	}
}
