package com.norako.fracturia.advancement;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.norako.fracturia.Fracturia;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Règles de comptage de la progression des avancements, réglables dans
 * {@code config/fracturia/advancements.json} (fichier créé avec les valeurs par défaut).
 *
 * <ul>
 *   <li>Les avancements <b>techniques</b> (sans affichage, comme les recettes) ne sont jamais comptés :
 *       ils n'apparaissent pas dans le menu.</li>
 *   <li>Les avancements <b>pas encore découverts</b> (pas encore montrés par Minecraft) sont comptés
 *       dans le total : la barre montre la vraie progression de l'arbre.</li>
 *   <li>Les avancements <b>secrets</b> suivent l'option {@code secret_counting} :
 *       {@code obtained_only} (par défaut : comptés seulement une fois obtenus, rien n'est révélé),
 *       {@code always} (toujours dans le total) ou {@code never} (jamais comptés).</li>
 *   <li>{@code count_roots} : compter ou non l'avancement racine de chaque arbre (oui par défaut).</li>
 * </ul>
 */
public final class AdvancementCountRules {
	public enum SecretCounting {
		OBTAINED_ONLY,
		ALWAYS,
		NEVER
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SecretCounting secretCounting = SecretCounting.OBTAINED_ONLY;
	private static boolean countRoots = true;

	private AdvancementCountRules() {
	}

	public static SecretCounting secretCounting() {
		return secretCounting;
	}

	public static boolean countRoots() {
		return countRoots;
	}

	/** Lit le fichier de réglages, ou le crée avec les valeurs par défaut s'il n'existe pas. */
	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(Fracturia.MOD_ID).resolve("advancements.json");
		try {
			if (Files.exists(path)) {
				try (Reader reader = Files.newBufferedReader(path)) {
					apply(GSON.fromJson(reader, FileData.class));
				}
			} else {
				Files.createDirectories(path.getParent());
				try (Writer writer = Files.newBufferedWriter(path)) {
					GSON.toJson(new FileData(SecretCounting.OBTAINED_ONLY.name().toLowerCase(Locale.ROOT), true), writer);
				}
			}
		} catch (IOException | JsonParseException | IllegalArgumentException e) {
			Fracturia.LOGGER.warn("Réglages des avancements illisibles ({}), valeurs par défaut utilisées", path, e);
			secretCounting = SecretCounting.OBTAINED_ONLY;
			countRoots = true;
		}
	}

	private static void apply(FileData data) {
		if (data == null) {
			return;
		}
		if (data.secret_counting != null) {
			secretCounting = SecretCounting.valueOf(data.secret_counting.toUpperCase(Locale.ROOT));
		}
		if (data.count_roots != null) {
			countRoots = data.count_roots;
		}
	}

	/** Contenu du fichier JSON. */
	private static final class FileData {
		String secret_counting;
		Boolean count_roots;

		FileData(String secretCounting, Boolean countRoots) {
			this.secret_counting = secretCounting;
			this.count_roots = countRoots;
		}
	}
}
