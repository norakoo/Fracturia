package com.norako.fracturia.client.ui.theme;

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
	OVERWORLD("overworld", Identifier.withDefaultNamespace("overworld"), 105, 0.75f, 1.15f, 40, 1.0f, 1.0f),
	NETHER("nether", Identifier.withDefaultNamespace("the_nether"), 358, 1.05f, 1.3f, 25, 1.5f, 1.05f),
	END("end", Identifier.withDefaultNamespace("the_end"), 300, 0.6f, 1.15f, 58, 0.7f, 1.05f),
	SIFT("sift", Fracturia.id("the_sift"), 15, 1.0f, 1.3f, 178, 1.4f, 1.0f),
	ARKONIA("arkonia", Fracturia.id("arkonia"), 280, 1.0f, 1.15f, 100, 1.2f, 1.0f),
	BIRUNIA("birunia", Fracturia.id("birunia"), 210, 1.0f, 1.2f, 45, 1.0f, 1.0f),
	ICEOLIA("iceolia", Fracturia.id("iceolia"), 198, 0.45f, 1.35f, 190, 0.6f, 1.15f),
	IRIDIA("iridia", Fracturia.id("iridia"), 18, 1.1f, 1.3f, 50, 1.5f, 1.1f),
	LUMINIA("luminia", Fracturia.id("luminia"), 45, 0.55f, 1.45f, 52, 0.9f, 1.15f),
	STELLARIA("stellaria", Fracturia.id("stellaria"), 225, 1.0f, 1.2f, 43, 1.0f, 1.05f),
	VELIA("velia", Fracturia.id("velia"), 140, 0.7f, 1.0f, 75, 1.1f, 1.0f),
	ZYPHIA("zyphia", Fracturia.id("zyphia"), 195, 1.0f, 1.05f, 182, 1.4f, 1.0f),
	XYLOGIA("xylogia", Fracturia.id("xylogia"), 325, 0.8f, 1.25f, 50, 0.9f, 1.1f);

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
