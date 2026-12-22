package com.norako.fracturia.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.theme.UiTheme;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

/**
 * Réglages côté joueur, dans {@code config/fracturia/client.json} (créé au premier lancement).
 *
 * <ul>
 *   <li>{@code menu_sounds} : sons des menus de Fracturia (oui par défaut) ;</li>
 *   <li>{@code menu_sounds_volume} : leur volume, de 0 à 1 (1 par défaut). Ils suivent aussi le
 *       curseur « Interface » des options de son de Minecraft.</li>
 *   <li>{@code ui_theme} : thème de l'interface en jeu, {@code auto} (celui de la dimension, par
 *       défaut) ou la clé d'un thème ({@code fracturia}, {@code overworld}, {@code nether},
 *       {@code end}, {@code sift}).</li>
 * </ul>
 */
public final class FracturiaClientConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static boolean menuSounds = true;
	private static float menuSoundsVolume = 1.0f;
	private static UiTheme uiTheme = UiTheme.AUTO;

	private FracturiaClientConfig() {
	}

	public static boolean menuSounds() {
		return menuSounds;
	}

	public static float menuSoundsVolume() {
		return menuSoundsVolume;
	}

	public static UiTheme uiTheme() {
		return uiTheme;
	}

	public static void setUiTheme(UiTheme value) {
		uiTheme = value;
	}

	public static void setMenuSounds(boolean value) {
		menuSounds = value;
	}

	public static void setMenuSoundsVolume(float value) {
		menuSoundsVolume = Mth.clamp(value, 0.0f, 1.0f);
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(Fracturia.MOD_ID).resolve("client.json");
	}

	/** Enregistre les réglages actuels (depuis le menu Options). */
	public static void save() {
		Path path = path();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(new FileData(menuSounds, menuSoundsVolume, uiTheme.key()), writer);
			}
		} catch (IOException e) {
			Fracturia.LOGGER.warn("Impossible d'enregistrer les réglages client ({})", path, e);
		}
	}

	/** Lit le fichier de réglages, ou le crée avec les valeurs par défaut s'il n'existe pas. */
	public static void load() {
		Path path = path();
		try {
			if (Files.exists(path)) {
				try (Reader reader = Files.newBufferedReader(path)) {
					FileData data = GSON.fromJson(reader, FileData.class);
					if (data != null) {
						if (data.menu_sounds != null) {
							menuSounds = data.menu_sounds;
						}
						if (data.menu_sounds_volume != null) {
							menuSoundsVolume = Mth.clamp(data.menu_sounds_volume, 0.0f, 1.0f);
						}
						uiTheme = UiTheme.byKey(data.ui_theme);
					}
				}
			} else {
				Files.createDirectories(path.getParent());
				try (Writer writer = Files.newBufferedWriter(path)) {
					GSON.toJson(new FileData(true, 1.0f, UiTheme.AUTO.key()), writer);
				}
			}
		} catch (IOException | JsonParseException e) {
			Fracturia.LOGGER.warn("Réglages client illisibles ({}), valeurs par défaut utilisées", path, e);
			menuSounds = true;
			menuSoundsVolume = 1.0f;
			uiTheme = UiTheme.AUTO;
		}
	}

	/** Contenu du fichier JSON. */
	private static final class FileData {
		Boolean menu_sounds;
		Float menu_sounds_volume;
		String ui_theme;

		FileData(Boolean menuSounds, Float menuSoundsVolume, String uiTheme) {
			this.menu_sounds = menuSounds;
			this.menu_sounds_volume = menuSoundsVolume;
			this.ui_theme = uiTheme;
		}
	}
}
