package com.norako.fracturia.client.ui.text;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Texte codé dans l'alphabet galactique de Minecraft (celui de la table d'enchantement), pour ce
 * que le joueur ne connaît pas encore.
 *
 * <p>Les lettres sont tirées au hasard à partir d'une graine fixe : le texte reste le même d'une
 * ouverture à l'autre, mais ne permet pas de deviner le vrai nom.
 */
public final class GalacticText {
	private static final FontDescription ALT_FONT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));
	private static final Style STYLE = Style.EMPTY.withFont(ALT_FONT);
	private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";

	private GalacticText() {
	}

	/** Un mot codé de {@code length} lettres, toujours le même pour une même graine. */
	public static Component coded(String seed, int length) {
		long state = seed.hashCode() * 0x9E3779B97F4A7C15L;
		StringBuilder text = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			state = state * 6364136223846793005L + 1442695040888963407L;
			text.append(LETTERS.charAt((int) ((state >>> 33) % LETTERS.length())));
		}
		return Component.literal(text.toString()).withStyle(STYLE);
	}
}
