package com.norako.fracturia.client.advancement.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/**
 * Petits outils de texte pour l'interface.
 */
public final class UiText {
	private static final String ELLIPSIS = "...";

	private UiText() {
	}

	/** Le texte, coupé avec « ... » s'il dépasse {@code maxWidth} pixels. */
	public static FormattedCharSequence ellipsize(Font font, Component text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text.getVisualOrderText();
		}
		int available = Math.max(0, maxWidth - font.width(ELLIPSIS));
		FormattedText cut = font.substrByWidth(text, available);
		return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of(ELLIPSIS)));
	}

	/** Le texte suivi de « ... » dans tous les cas, coupé pour tenir dans {@code maxWidth} pixels. */
	public static FormattedCharSequence ellipsizeForced(Font font, FormattedText text, int maxWidth) {
		int available = Math.max(0, maxWidth - font.width(ELLIPSIS));
		FormattedText cut = font.substrByWidth(text, available);
		return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of(ELLIPSIS)));
	}
}
