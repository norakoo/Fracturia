package com.norako.fracturia.client.screen.advancement.background;

import com.norako.fracturia.client.ui.background.BackgroundTheme;
import com.norako.fracturia.client.ui.background.ParallaxLayer;
import com.norako.fracturia.client.ui.background.ParticleStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Les ambiances de chaque catégorie, par clé de catégorie. Les visuels sont temporaires : la DA
 * peut remplacer les textures sans toucher au code. Une catégorie ajoutée par un autre mod
 * reçoit l'ambiance de la catégorie Minecraft.
 */
public final class CategoryThemes {
	private static final Map<String, BackgroundTheme> THEMES = new HashMap<>();
	private static final String FOLDER = "advancements/backgrounds/";
	private static final float FAR = 0.08f;
	private static final float MID = 0.22f;
	private static final float NEAR = 0.45f;

	static {
		register("adventure", 0x0E1A2A, 0x2A2440, new ParticleStyle(0xFFC8B88A, 0xFFE8E0FF, 26, 4.0f, -1.5f, 3.0f, false, 0.3f));
		register("story", 0x0B1430, 0x1B2B4A, new ParticleStyle(0xFFE8E0FF, 0xFFB8C8FF, 22, 3.0f, 2.0f, 4.0f, true, 0.3f));
		register("end", 0x05030C, 0x140A24, new ParticleStyle(0xFFB070FF, 0xFF8C6FE0, 34, 0.0f, -5.0f, 2.0f, true, 0.35f));
		register("nether", 0x1A0505, 0x3A0C08, new ParticleStyle(0xFFFF8A2A, 0xFF8A7A78, 36, 2.0f, -9.0f, 3.0f, false, 0.4f));
		register("husbandry", 0x0A1A18, 0x16302A, new ParticleStyle(0xFFD8F07A, 0xFFF3D68A, 20, 2.0f, -1.0f, 6.0f, true, 0.35f));
		register("sift", 0x0C2A40, 0x3A1E4E, new ParticleStyle(0xFF8BE0EC, 0xFFDA8EF2, 34, 3.0f, -3.0f, 4.0f, true, 0.4f));
		register("fracturia", 0x07040F, 0x1A0D30, new ParticleStyle(0xFFB49CFF, 0xFF6E58B8, 30, 5.0f, -3.0f, 2.0f, true, 0.4f));
	}

	private CategoryThemes() {
	}

	private static void register(String key, int skyTop, int skyBottom, ParticleStyle particles) {
		THEMES.put(key, new BackgroundTheme(skyTop, skyBottom, List.of(
			ParallaxLayer.of(FOLDER + key + "/far", FAR),
			ParallaxLayer.of(FOLDER + key + "/mid", MID),
			ParallaxLayer.of(FOLDER + key + "/near", NEAR)
		), particles, 0x40070611));
	}

	/** L'ambiance d'une catégorie (ou celle de Minecraft pour une catégorie inconnue). */
	public static BackgroundTheme forCategory(String key) {
		BackgroundTheme theme = THEMES.get(key);
		return theme != null ? theme : THEMES.get("story");
	}
}
