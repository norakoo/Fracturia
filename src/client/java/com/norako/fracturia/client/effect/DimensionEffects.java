package com.norako.fracturia.client.effect;

import com.norako.fracturia.client.theme.UiTheme;
import com.norako.fracturia.client.theme.UiThemes;

/** Effets de mort, de réapparition et d'annonce des succès de chaque thème. */
public final class DimensionEffects {
	private DimensionEffects() {
	}

	/** Un nouvel effet (avec ses propres particules) pour ce thème. */
	public static DimensionEffect create(UiTheme theme) {
		return switch (theme) {
			case OVERWORLD -> new OverworldEffect();
			case NETHER -> new NetherEffect();
			case END -> new EndEffect();
			case SIFT -> new SiftEffect();
			default -> {
				DimensionEffect celestial = CelestialEffects.create(theme);
				yield celestial != null ? celestial : new FracturiaEffect();
			}
		};
	}

	/** Effet du thème de la partie en cours. */
	public static DimensionEffect current() {
		return create(UiThemes.current());
	}
}
