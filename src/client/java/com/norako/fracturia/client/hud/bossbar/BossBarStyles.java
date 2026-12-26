package com.norako.fracturia.client.hud.bossbar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;

/**
 * Côté client : quelle barre de boss utilise quel style personnalisé, et où en est sa petite jauge.
 * Rempli par les messages du serveur, vidé à la déconnexion.
 */
public final class BossBarStyles {
	private static final Map<UUID, Identifier> STYLES = new HashMap<>();
	private static final Map<UUID, Float> GAUGES = new HashMap<>();

	private BossBarStyles() {
	}

	public static void put(UUID barId, Identifier style) {
		STYLES.put(barId, style);
	}

	/** Style de la barre, ou {@code null} si elle utilise l'apparence vanilla. */
	public static Identifier get(UUID barId) {
		return STYLES.get(barId);
	}

	public static void putGauge(UUID barId, float value) {
		GAUGES.put(barId, value);
	}

	/** Remplissage de la petite jauge, de 0 à 1. */
	public static float gauge(UUID barId) {
		return GAUGES.getOrDefault(barId, 1.0f);
	}

	public static void remove(UUID barId) {
		STYLES.remove(barId);
		GAUGES.remove(barId);
	}

	public static void clear() {
		STYLES.clear();
		GAUGES.clear();
	}
}
