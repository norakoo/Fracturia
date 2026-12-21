package com.norako.fracturia.client.theme;

import com.norako.fracturia.Fracturia;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Thèmes de l'interface en jeu. Chaque dimension a le sien ; {@link #FRACTURIA} (le violet
 * d'origine) sert aussi pour les dimensions qui n'ont pas encore de thème.
 *
 * <p>Un thème transforme les couleurs de Fracturia : la famille violette (fonds, bords, texte
 * lilas) prend la teinte {@code primaryHue}, la famille dorée (titres, cadres de sélection) prend
 * la teinte {@code accentHue}. La saturation et la luminosité sont multipliées, ce qui garde les
 * contrastes. Les sprites du thème sont rangés dans {@code sprites/theme/<clé>/} et ont été générés
 * avec exactement la même transformation (plus une couleur de cœurs propre au thème).
 *
 * <p>{@link #AUTO} n'est pas un thème : c'est le choix « suivre la dimension » du menu Options.
 */
public enum UiTheme {
	AUTO("auto", null, 0, 1, 1, 0, 1, 1),
	FRACTURIA("fracturia", null, 0, 1, 1, 0, 1, 1),
	OVERWORLD("overworld", Identifier.withDefaultNamespace("overworld"), 30, 0.55f, 1.0f, 95, 1.1f, 0.95f),
	NETHER("nether", Identifier.withDefaultNamespace("the_nether"), 355, 0.9f, 0.95f, 28, 1.4f, 1.0f),
	END("end", Identifier.withDefaultNamespace("the_end"), 280, 0.5f, 0.9f, 150, 1.3f, 0.95f),
	SIFT("sift", Fracturia.id("the_sift"), 18, 0.9f, 1.05f, 175, 1.3f, 0.95f);

	private final String key;
	private final @Nullable Identifier dimension;
	final float primaryHue;
	final float primarySaturation;
	final float primaryValue;
	final float accentHue;
	final float accentSaturation;
	final float accentValue;

	UiTheme(String key, @Nullable Identifier dimension, float primaryHue, float primarySaturation, float primaryValue,
		float accentHue, float accentSaturation, float accentValue) {
		this.key = key;
		this.dimension = dimension;
		this.primaryHue = primaryHue;
		this.primarySaturation = primarySaturation;
		this.primaryValue = primaryValue;
		this.accentHue = accentHue;
		this.accentSaturation = accentSaturation;
		this.accentValue = accentValue;
	}

	public String key() {
		return key;
	}

	/** Dimension qui porte ce thème (aucune pour Fracturia et Automatique). */
	public @Nullable Identifier dimension() {
		return dimension;
	}

	/** Vrai pour le violet d'origine : rien n'est transformé. */
	public boolean isOriginal() {
		return this == FRACTURIA || this == AUTO;
	}

	public Component displayName() {
		return Component.translatable("options.fracturia.ui_theme." + key);
	}

	/** Thème dont la clé est donnée, ou {@link #AUTO} si elle est inconnue. */
	public static UiTheme byKey(@Nullable String key) {
		if (key != null) {
			String lower = key.toLowerCase(Locale.ROOT);
			for (UiTheme theme : values()) {
				if (theme.key.equals(lower)) {
					return theme;
				}
			}
		}
		return AUTO;
	}

	/** Thème d'une dimension, ou {@link #FRACTURIA} si elle n'en a pas encore. */
	public static UiTheme forDimension(@Nullable Identifier dimension) {
		if (dimension != null) {
			for (UiTheme theme : values()) {
				if (dimension.equals(theme.dimension)) {
					return theme;
				}
			}
		}
		return FRACTURIA;
	}
}
