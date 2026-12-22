package com.norako.fracturia.client.hud.bossbar;

import com.norako.fracturia.Fracturia;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Catalogue côté client des styles de barre de boss HD, par identifiant de style.
 * Chaque boss qui a sa propre barre y déclare la sienne.
 */
public final class HdBossBarStyles {
	private static final Map<Identifier, HdBossBarStyle> STYLES = new HashMap<>();

	private HdBossBarStyles() {
	}

	public static void register(Identifier id, HdBossBarStyle style) {
		STYLES.put(id, style);
	}

	public static HdBossBarStyle get(Identifier id) {
		return id == null ? null : STYLES.get(id);
	}

	/** Styles fournis par Fracturia. */
	public static void registerDefaults() {
		Identifier testBoss = Fracturia.id("test_boss");
		register(testBoss, HdBossBarStyle.builder(testBoss, 2167, 298, 164, 2003).build());
	}
}
