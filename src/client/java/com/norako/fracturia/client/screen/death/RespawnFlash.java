package com.norako.fracturia.client.screen.death;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.effect.dimension.DimensionEffect;
import com.norako.fracturia.client.ui.effect.dimension.DimensionEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Flash de la réapparition, propre à la dimension où l'on est mort ({@link DimensionEffect#extractFlash}). Il monte quand la faille de l'écran de mort se referme, tient
 * jusqu'à ce que le joueur soit réapparu (Minecraft a alors un nouveau joueur), puis s'efface sur le jeu. Il est dessiné par-dessus tout
 * (GuiFlashMixin), pour continuer même quand l'écran de mort est fermé ou remplacé par le
 * chargement d'une autre dimension.
 */
public final class RespawnFlash {
	private static final float RISE = 0.12f;
	private static final float FADE = 0.8f;
	/** Si la réapparition n'arrive jamais (serveur qui ne répond pas...), le flash s'efface quand même. */
	private static final float MAX_HOLD = 5.0f;

	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static boolean active;
	private static float time;
	/** Instant où le flash commence à s'effacer, ou négatif tant qu'il tient. */
	private static float fadeStart = -1.0f;
	/** Hauteur (en part de l'écran) de la ligne où la faille s'est refermée. */
	private static float lineY = 0.5f;
	/** Le joueur mort : quand Minecraft en a un autre, c'est qu'on est réapparu. */
	private static LocalPlayer deadPlayer;
	/** Effet de la dimension de la mort, gardé pendant tout le flash (on change souvent de dimension en réapparaissant). */
	private static DimensionEffect effect;

	private RespawnFlash() {
	}

	/** Lance le flash pour ce joueur mort, centré sur la hauteur {@code lineY} (part de l'écran, de 0 à 1). */
	public static void start(LocalPlayer deadPlayer, float lineY, DimensionEffect effect) {
		RespawnFlash.deadPlayer = deadPlayer;
		RespawnFlash.lineY = lineY;
		RespawnFlash.effect = effect;
		active = true;
		time = 0.0f;
		fadeStart = -1.0f;
		CLOCK.tick();
	}

	public static void extract(GuiGraphicsExtractor graphics) {
		if (!active) {
			return;
		}
		time += CLOCK.tick();
		if (fadeStart < 0.0f && (time > MAX_HOLD || Minecraft.getInstance().player != deadPlayer)) {
			fadeStart = time;
		}
		float strength = Mth.clamp(time / RISE, 0.0f, 1.0f);
		if (fadeStart >= 0.0f) {
			float fade = Mth.clamp((time - fadeStart) / FADE, 0.0f, 1.0f);
			strength *= (1.0f - fade) * (1.0f - fade);
			if (fade >= 1.0f) {
				active = false;
				deadPlayer = null;
				return;
			}
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		graphics.nextStratum();
		if (effect == null) {
			effect = DimensionEffects.current();
		}
		effect.extractFlash(graphics, width, height, strength, lineY, time);
	}
}
