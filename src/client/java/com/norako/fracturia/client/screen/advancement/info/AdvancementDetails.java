package com.norako.fracturia.client.screen.advancement.info;

import com.norako.fracturia.client.screen.advancement.tree.NodeState;
import com.norako.fracturia.client.screen.advancement.tree.TreeNode;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.text.UiText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * Panneau de détails de l'avancement sélectionné, dans la zone d'informations du bas :
 * icône, nom, type et état à droite, description (une ou deux lignes selon la place), progression.
 *
 * <p>Les lignes sont recalculées seulement quand l'avancement, son état ou la taille changent.
 */
public final class AdvancementDetails {
	private static final int TITLE_COLOR = 0xFFF1EDFF;
	private static final int DESCRIPTION_COLOR = 0xFFB3ADCC;
	private static final int BAR_BACK = 0xFF2A2350;
	private static final int BAR_FILL = 0xFF8C6FE0;
	private static final int BAR_WIDTH = 60;

	private TreeNode node;
	private int cachedWidth = -1;
	private int cachedHeight = -1;
	private FormattedCharSequence title;
	private Component subtitle;
	private Component progress;
	private final List<FormattedCharSequence> description = new ArrayList<>(2);

	public void extract(GuiGraphicsExtractor graphics, Font font, TreeNode selected, UiRect area) {
		if (selected != node || area.width() != cachedWidth || area.height() != cachedHeight) {
			node = selected;
			cachedWidth = area.width();
			cachedHeight = area.height();
			layout(font, area);
		}

		int iconY = area.centerY() - 8;
		if (node.state() == NodeState.SECRET) {
			graphics.centeredText(font, "?", area.x() + 8, iconY + 4, AdvancementTexts.SECRET_COLOR);
		} else {
			graphics.item(node.icon(), area.x(), iconY);
		}

		int textX = area.x() + 16 + 8;
		int lineHeight = font.lineHeight + 2;
		int blockHeight = font.lineHeight + description.size() * lineHeight;
		int y = area.centerY() - blockHeight / 2;
		graphics.text(font, title, textX, y, TITLE_COLOR, true);
		for (FormattedCharSequence line : description) {
			y += lineHeight;
			graphics.text(font, line, textX, y, DESCRIPTION_COLOR, false);
		}

		// À droite : « Type · État » puis la progression éventuelle.
		int rightBlock = font.lineHeight + (progress != null ? lineHeight : 0);
		int ry = area.centerY() - rightBlock / 2;
		graphics.text(font, subtitle, area.right() - font.width(subtitle), ry, 0xFFFFFFFF, false);
		if (progress != null) {
			ry += lineHeight;
			int progressWidth = font.width(progress);
			graphics.text(font, progress, area.right() - progressWidth, ry, TITLE_COLOR, false);
			int barRight = area.right() - progressWidth - 5;
			int barY = ry + font.lineHeight / 2 - 1;
			graphics.fill(barRight - BAR_WIDTH, barY, barRight, barY + 3, BAR_BACK);
			int filled = Math.round(BAR_WIDTH * AdvancementTexts.progressRatio(node));
			if (filled > 0) {
				graphics.fill(barRight - BAR_WIDTH, barY, barRight - BAR_WIDTH + filled, barY + 3, BAR_FILL);
			}
		}
	}

	private void layout(Font font, UiRect area) {
		subtitle = AdvancementTexts.typeAndState(node);
		progress = AdvancementTexts.progressText(node);
		int rightWidth = font.width(subtitle);
		if (progress != null) {
			rightWidth = Math.max(rightWidth, BAR_WIDTH + 5 + font.width(progress));
		}
		int textWidth = Math.max(20, area.width() - 16 - 8 - rightWidth - 10);
		title = UiText.ellipsize(font, AdvancementTexts.title(node), textWidth);

		description.clear();
		int lineHeight = font.lineHeight + 2;
		int maxLines = Math.max(1, Math.min(2, (area.height() - font.lineHeight) / lineHeight));
		List<FormattedText> lines = font.getSplitter().splitLines(AdvancementTexts.description(node), textWidth, Style.EMPTY);
		int kept = Math.min(lines.size(), maxLines);
		for (int i = 0; i < kept; i++) {
			boolean cut = i == kept - 1 && lines.size() > kept;
			// Trop long : la dernière ligne gardée se termine par « ... ».
			description.add(cut
				? UiText.ellipsizeForced(font, lines.get(i), textWidth)
				: Language.getInstance().getVisualOrder(lines.get(i)));
		}
	}
}
