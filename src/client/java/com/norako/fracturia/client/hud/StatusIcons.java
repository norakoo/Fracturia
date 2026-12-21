package com.norako.fracturia.client.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.Fracturia;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Icônes du HUD façon Fracturia : cœurs de cristal facettés (rouges, dorés pour l'absorption, verts
 * empoisonnés, sombres du Wither, bleus gelés, couronnés d'or en hardcore, lilas pour la monture),
 * écu lilas à gemme dorée, cuisse rôtie, bulle irisée, fonds d'effets, viseur, indicateurs
 * d'attaque, barres de saut et de localisation.
 *
 * <p>Minecraft garde toute sa logique (clignotement, cœurs qui tremblent, vague de régénération,
 * bulles qui éclatent...) : on échange seulement chaque sprite {@code minecraft:hud/...} contre le
 * sprite de même nom {@code fracturia:hud/...}.
 */
public final class StatusIcons {
	private static final String[] HEART_TYPES = {"", "poisoned_", "withered_", "absorbing_", "frozen_"};
	private static final String[] OTHERS = {
		"armor_empty", "armor_half", "armor_full",
		"food_empty", "food_half", "food_full", "food_empty_hunger", "food_half_hunger", "food_full_hunger",
		"air", "air_bursting", "air_empty",
		"heart/vehicle_container", "heart/vehicle_full", "heart/vehicle_half",
		"effect_background", "effect_background_ambient",
		"crosshair", "crosshair_attack_indicator_background", "crosshair_attack_indicator_progress", "crosshair_attack_indicator_full",
		"hotbar_attack_indicator_background", "hotbar_attack_indicator_progress",
		"jump_bar_background", "jump_bar_cooldown", "jump_bar_progress", "locator_bar_background"
	};
	private static final Map<Identifier, Identifier> SPRITES = new HashMap<>();

	private static final int DANGER_COLOR = 0xE0304F;

	static {
		for (String type : HEART_TYPES) {
			for (String hardcore : new String[] {"", "hardcore_"}) {
				for (String shape : new String[] {"full", "half"}) {
					for (String blink : new String[] {"", "_blinking"}) {
						put("hud/heart/" + type + hardcore + shape + blink);
					}
				}
			}
		}
		for (String hardcore : new String[] {"", "_hardcore"}) {
			for (String blink : new String[] {"", "_blinking"}) {
				put("hud/heart/container" + hardcore + blink);
			}
		}
		for (String name : OTHERS) {
			put("hud/" + name);
		}
	}

	private StatusIcons() {
	}

	private static void put(String path) {
		SPRITES.put(Identifier.withDefaultNamespace(path), Fracturia.id(path));
	}

	/** Dessine la version Fracturia du sprite s'il y en a une, sinon le sprite d'origine. */
	public static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		blit(graphics, RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
	}

	/**
	 * Pareil, en gardant le pipeline de Minecraft pour un sprite qu'on ne remplace pas (le viseur
	 * vanilla s'affiche en couleurs inversées ; le nôtre, cerclé de sombre, est dessiné normalement).
	 */
	public static void blit(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		Identifier ours = SPRITES.get(sprite);
		if (ours != null) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ours, x, y, width, height);
		} else {
			graphics.blitSprite(pipeline, sprite, x, y, width, height);
		}
	}

	/** Version « morceau de sprite » (jauges qui se remplissent). */
	public static void blitRegion(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight,
		int u, int v, int x, int y, int width, int height) {
		Identifier ours = SPRITES.get(sprite);
		if (ours != null) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ours, spriteWidth, spriteHeight, u, v, x, y, width, height);
		} else {
			graphics.blitSprite(pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
		}
	}

	/**
	 * Lueur rouge qui bat sous les cœurs quand il reste 20 % de vie ou moins. Plus la vie est
	 * basse, plus elle bat vite.
	 */
	public static void dangerGlow(GuiGraphicsExtractor graphics, int xLeft, int yLineBase, float maxHealth, int currentHealth) {
		if (currentHealth <= 0 || maxHealth <= 0.0f || currentHealth > maxHealth * 0.2f) {
			return;
		}
		float period = currentHealth <= maxHealth * 0.1f ? 650.0f : 1000.0f;
		float beat = 0.5f + 0.5f * Mth.sin((Util.getMillis() % (long) period) / period * Mth.TWO_PI);
		int width = 120;
		int height = 36;
		int x = xLeft + 40 - width / 2;
		int y = yLineBase + 4 - height / 2;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HudSprites.GLOW, x, y, width, height,
			ARGB.color(0.40f + 0.40f * beat, DANGER_COLOR));
	}
}
